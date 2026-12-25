const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { GoogleAuth } = require("google-auth-library");

initializeApp();

const DATABASE_ID =
  process.env.VYORA_DATABASE_ID ||
  "ai-studio-android-vyora-7f9f7978-45a8-43b3-b7cc-7b3b7ff862f1";
const ANDROID_PACKAGE_NAME =
  process.env.VYORA_PACKAGE_NAME || "com.aistudio.vyora.kxpzqm";

const db = getFirestore(DATABASE_ID);

// Exact catalog mapping matching app/src/main/java/com/example/data/model/ExpansionModels.kt
const CREDIT_PACKS = {
  pack_500: { credits: 500, amountCents: 299 },
  pack_1200: { credits: 1200, amountCents: 599 },
  pack_3000: { credits: 3000, amountCents: 1299 },
};

const MEMBERSHIP_TIERS = {
  tier_nova: { tier: "NOVA", amountCents: 499 },
  tier_cosmic: { tier: "COSMIC", amountCents: 1199 },
  tier_founder: { tier: "FOUNDER", amountCents: 2499 },
};

/**
 * Background FCM push sender.
 * Watches newly created docs in `notifications` and delivers multicast alerts
 * to every opted-in Android device registered in `user_devices`.
 * Automatically cleans up invalid/expired FCM tokens.
 */
exports.sendPushOnNotification = onDocumentCreated(
  {
    database: DATABASE_ID,
    document: "notifications/{notificationId}",
    retry: false,
  },
  async (event) => {
    const data = event.data?.data();
    if (!data || !data.userId || data.read === true) return;

    const deviceSnap = await db
      .collection("user_devices")
      .where("userId", "==", data.userId)
      .where("notificationsEnabled", "==", true)
      .get();

    const tokenDocs = [];
    deviceSnap.forEach((doc) => {
      const token = doc.get("fcmToken");
      if (typeof token === "string" && token.length > 20) {
        tokenDocs.push({ ref: doc.ref, token });
      }
    });

    if (tokenDocs.length === 0) return;

    const title = String(data.title || "VYORA").slice(0, 100);
    const body = String(data.body || "You have a new update.").slice(0, 240);

    const response = await getMessaging().sendEachForMulticast({
      tokens: tokenDocs.map((d) => d.token),
      notification: { title, body },
      data: {
        notificationId: event.params.notificationId,
        category: String(data.category || "SYSTEM"),
        title,
        body,
      },
      android: {
        priority: "high",
        notification: { channelId: "vyora_alerts" },
      },
    });

    // Prune unregistered / invalid tokens to keep device registry clean
    const cleanup = [];
    response.responses.forEach((res, idx) => {
      const code = res.error?.code || "";
      if (
        !res.success &&
        (code === "messaging/registration-token-not-registered" ||
          code === "messaging/invalid-registration-token")
      ) {
        cleanup.push(
          tokenDocs[idx].ref.update({
            fcmToken: "",
            updatedAt: FieldValue.serverTimestamp(),
          })
        );
      }
    });
    if (cleanup.length > 0) {
      await Promise.allSettled(cleanup);
    }
  }
);

async function verifyWithGooglePlay({ productId, purchaseToken, isSubscription }) {
  const auth = new GoogleAuth({
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const client = await auth.getClient();
  const base = `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodeURIComponent(
    ANDROID_PACKAGE_NAME
  )}`;
  const url = isSubscription
    ? `${base}/purchases/subscriptionsv2/tokens/${encodeURIComponent(purchaseToken)}`
    : `${base}/purchases/products/${encodeURIComponent(productId)}/tokens/${encodeURIComponent(
        purchaseToken
      )}`;

  const res = await client.request({ url, method: "GET" });
  const body = res.data || {};
  if (isSubscription) {
    const state = String(body.subscriptionState || "");
    const active =
      state === "SUBSCRIPTION_STATE_ACTIVE" ||
      state === "SUBSCRIPTION_STATE_IN_GRACE_PERIOD";
    return { valid: active, providerOrderId: String(body.latestOrderId || "") };
  }
  // purchaseState === 0 means Purchased (1 = Canceled, 2 = Pending)
  return {
    valid: body.purchaseState === 0,
    providerOrderId: String(body.orderId || ""),
  };
}

/**
 * Zero-trust Google Play purchase verifier & atomic fulfillment handler.
 * Never grants entitlements unless Google Play Developer API confirms the receipt.
 */
exports.verifyPlayPurchase = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Sign in required to verify purchases.");
  }

  const uid = request.auth.uid;
  const { orderId, productId, purchaseToken, isSubscription } = request.data || {};
  if (!productId || !purchaseToken) {
    throw new HttpsError("invalid-argument", "Missing productId or purchaseToken.");
  }

  const pack = CREDIT_PACKS[productId];
  const membership = MEMBERSHIP_TIERS[productId];
  if (!pack && !membership) {
    throw new HttpsError("invalid-argument", `Unknown product SKU: ${productId}`);
  }
  if (Boolean(isSubscription) !== Boolean(membership)) {
    throw new HttpsError("invalid-argument", "Product type mismatch.");
  }

  let verification;
  try {
    verification = await verifyWithGooglePlay({
      productId,
      purchaseToken,
      isSubscription: Boolean(isSubscription),
    });
  } catch (err) {
    throw new HttpsError(
      "failed-precondition",
      "Play Developer API verification is not authorized yet for this project."
    );
  }

  if (!verification.valid) {
    throw new HttpsError("permission-denied", "Purchase receipt was not confirmed by Google Play.");
  }

  const txId = orderId || verification.providerOrderId || `gp_${Date.now()}`;
  const txRef = db.collection("transactions").document(txId);
  const userRef = db.collection("users").document(uid);
  const notifRef = db.collection("notifications").document();
  const orderRef = orderId ? db.collection("order_requests").document(orderId) : null;

  await db.runTransaction(async (tx) => {
    const existingTx = await tx.get(txRef);
    if (existingTx.exists) {
      throw new HttpsError("already-exists", "Purchase has already been fulfilled.");
    }
    const userSnap = await tx.get(userRef);
    if (!userSnap.exists) {
      throw new HttpsError("not-found", "User account not found.");
    }
    const currentCredits = Number(userSnap.get("creditsBalance") || 0);
    const memberRef = db.collection("memberships").document(uid);
    const existingMember = membership ? await tx.get(memberRef) : null;

    if (pack) {
      tx.update(userRef, {
        creditsBalance: currentCredits + pack.credits,
        updatedAt: FieldValue.serverTimestamp(),
      });
    } else if (membership) {
      tx.update(userRef, {
        membershipTier: membership.tier,
        updatedAt: FieldValue.serverTimestamp(),
      });
      if (existingMember && existingMember.exists) {
        tx.update(memberRef, {
          tier: membership.tier,
          status: "ACTIVE",
          provider: "GOOGLE_PLAY",
          productId,
          verified: true,
          updatedAt: FieldValue.serverTimestamp(),
        });
      } else {
        tx.set(memberRef, {
          userId: uid,
          tier: membership.tier,
          status: "ACTIVE",
          provider: "GOOGLE_PLAY",
          productId,
          verified: true,
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
      }
    }

    if (orderRef) {
      const ordSnap = await tx.get(orderRef);
      if (ordSnap.exists && ordSnap.get("userId") === uid) {
        tx.update(orderRef, {
          status: "FULFILLED",
          fulfillmentNote: `Verified via Google Play (${verification.providerOrderId || txId})`,
          updatedAt: FieldValue.serverTimestamp(),
        });
      }
    }

    tx.set(txRef, {
      userId: uid,
      kind: membership ? "SUBSCRIPTION" : "CREDITS",
      amountCents: membership ? membership.amountCents : pack.amountCents,
      currency: "USD",
      provider: "GOOGLE_PLAY",
      status: "SUCCEEDED",
      referenceId: verification.providerOrderId || txId,
      createdAt: FieldValue.serverTimestamp(),
    });

    tx.set(notifRef, {
      userId: uid,
      title: "Purchase Activated",
      body: membership
        ? `${membership.tier} membership is now active.`
        : `${pack.credits} Star Credits have been added to your account.`,
      category: membership ? "MEMBERSHIP" : "MARKETPLACE",
      read: false,
      createdAt: FieldValue.serverTimestamp(),
      updatedAt: FieldValue.serverTimestamp(),
    });
  });

  return { ok: true, transactionId: txId };
});
