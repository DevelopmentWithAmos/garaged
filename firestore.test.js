const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_alice";
const OTHER_OWNER_UID = "owner_bob";
const STAFF_UID = "staff_rahul";
const ADMIN_UID = "admin_root";
const ADMIN_EMAIL = "builtbiamos@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast() {
  return new Date(Date.now() - 2000);
}

function futureDays(days) {
  return new Date(Date.now() + days * 24 * 60 * 60 * 1000);
}

function validGarage(ownerId, status = "PENDING") {
  const ts = nowPast();
  return {
    ownerId,
    garageName: "Apex Precision Auto",
    garageType: "BOTH",
    contactNumber: "+919876543210",
    address: "42 Industrial Ring Road",
    city: "Bengaluru",
    state: "Karnataka",
    pinCode: "560001",
    registrationStatus: status,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validUser(uid, garageId, role = "OWNER") {
  const ts = nowPast();
  return {
    uid,
    fullName: "Alice Sharma",
    email: "alice@garage.example",
    mobile: "+919876543210",
    role,
    garageId,
    active: true,
    emailVerified: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validMember(uid, role = "STAFF", permissions = ["customer.view", "vehicle.view"]) {
  const ts = nowPast();
  return {
    uid,
    fullName: "Rahul Verma",
    email: "rahul@garage.example",
    role,
    designation: role === "STAFF" ? "Service Advisor" : "",
    specialization: role === "MECHANIC" ? "Car Mechanic" : "",
    active: true,
    permissions,
    joinedAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(OWNER_UID).get());
  await assertFails(db.collection("garages").doc("garage_1").get());
  await assertFails(db.collection("garages").doc("garage_1").collection("members").doc(STAFF_UID).get());
  await assertFails(db.collection("auditLogs").get());
});

test("Atomic onboarding batch creates PENDING garage, OWNER user, and OWNER member", async () => {
  const db = testEnv.authenticatedContext(OWNER_UID, {
    email: "alice@garage.example",
    email_verified: true,
  }).firestore();

  const batch = db.batch();
  batch.set(db.collection("garages").doc("garage_alice"), validGarage(OWNER_UID, "PENDING"));
  batch.set(db.collection("users").doc(OWNER_UID), validUser(OWNER_UID, "garage_alice", "OWNER"));
  batch.set(
    db.collection("garages").doc("garage_alice").collection("members").doc(OWNER_UID),
    validMember(OWNER_UID, "OWNER", ["garage.manage", "staff.manage"])
  );
  await assertSucceeds(batch.commit());
});

test("Owner cannot self-assign ADMIN or grant platform.manage permissions", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("garages").doc("garage_alice").set(validGarage(OWNER_UID, "ACTIVE"));
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  await assertFails(
    ownerDb.collection("garages").doc("garage_alice").collection("members").doc(STAFF_UID).set(
      validMember(STAFF_UID, "STAFF", ["customer.view", "platform.manage"])
    )
  );
  await assertFails(
    ownerDb.collection("garages").doc("garage_alice").collection("members").doc(STAFF_UID).set(
      validMember(STAFF_UID, "STAFF", ["customer.view", "subscription.manage"])
    )
  );
});

test("Active Owner can update Staff permissions and write append-only permissionLogs", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("garages").doc("garage_alice").set(validGarage(OWNER_UID, "ACTIVE"));
    await db.collection("garages").doc("garage_alice").collection("members").doc(STAFF_UID).set(
      validMember(STAFF_UID, "STAFF", ["customer.view"])
    );
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const batch = ownerDb.batch();
  batch.update(
    ownerDb.collection("garages").doc("garage_alice").collection("members").doc(STAFF_UID),
    {
      permissions: ["customer.view", "invoice.create", "invoice.finalize"],
      updatedAt: nowPast(),
    }
  );
  batch.set(
    ownerDb.collection("garages").doc("garage_alice").collection("permissionLogs").doc("log_1"),
    {
      changedBy: OWNER_UID,
      targetUserId: STAFF_UID,
      targetName: "Rahul Verma",
      previousPermissions: ["customer.view"],
      updatedPermissions: ["customer.view", "invoice.create", "invoice.finalize"],
      reason: "Promoted to Billing Staff",
      createdAt: nowPast(),
    }
  );
  await assertSucceeds(batch.commit());

  // Append-only logs cannot be tampered with or deleted
  await assertFails(
    ownerDb.collection("garages").doc("garage_alice").collection("permissionLogs").doc("log_1").update({
      reason: "Tampered",
    })
  );
  await assertFails(
    ownerDb.collection("garages").doc("garage_alice").collection("permissionLogs").doc("log_1").delete()
  );
});

test("Staff cannot modify their own role/permissions or read another garage's members", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("garages").doc("garage_alice").set(validGarage(OWNER_UID, "ACTIVE"));
    await db.collection("garages").doc("garage_bob").set(validGarage(OTHER_OWNER_UID, "ACTIVE"));
    await db.collection("garages").doc("garage_alice").collection("members").doc(STAFF_UID).set(
      validMember(STAFF_UID, "STAFF", ["customer.view"])
    );
  });

  const staffDb = testEnv.authenticatedContext(STAFF_UID).firestore();
  // Can read own membership record
  await assertSucceeds(
    staffDb.collection("garages").doc("garage_alice").collection("members").doc(STAFF_UID).get()
  );
  // Cannot self-escalate permissions
  await assertFails(
    staffDb.collection("garages").doc("garage_alice").collection("members").doc(STAFF_UID).update({
      permissions: ["customer.view", "staff.manage"],
      updatedAt: nowPast(),
    })
  );
  // Cannot list all members or read another garage
  await assertFails(staffDb.collection("garages").doc("garage_alice").collection("members").get());
  await assertFails(staffDb.collection("garages").doc("garage_bob").get());
});

test("Cross-garage Owner cannot read or edit another garage's members or permission logs", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("garages").doc("garage_alice").set(validGarage(OWNER_UID, "ACTIVE"));
    await db.collection("garages").doc("garage_bob").set(validGarage(OTHER_OWNER_UID, "ACTIVE"));
    await db.collection("garages").doc("garage_bob").collection("members").doc("bob_staff").set(
      validMember("bob_staff", "STAFF", ["customer.view"])
    );
  });

  const aliceDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  await assertFails(
    aliceDb.collection("garages").doc("garage_bob").collection("members").get()
  );
  await assertFails(
    aliceDb.collection("garages").doc("garage_bob").collection("permissionLogs").get()
  );
});

test("Audit logs are append-only and verified Admin can approve garages", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("garages").doc("garage_alice").set(validGarage(OWNER_UID, "PENDING"));
  });

  const spoofDb = testEnv.authenticatedContext("spoof", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofDb.collection("garages").doc("garage_alice").update({
      registrationStatus: "ACTIVE",
      updatedAt: nowPast(),
    })
  );

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    adminDb.collection("garages").doc("garage_alice").update({
      registrationStatus: "ACTIVE",
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    adminDb.collection("auditLogs").doc("audit_1").set({
      actorUid: ADMIN_UID,
      garageId: "garage_alice",
      action: "GARAGE_APPROVED",
      targetType: "GARAGE",
      targetId: "garage_alice",
      summary: "Approved garage registration",
      createdAt: nowPast(),
    })
  );
  await assertFails(
    adminDb.collection("auditLogs").doc("audit_1").delete()
  );
});

test("Secondary verified admin email (amosanand871@gmail.com) gets admin access only when email is verified", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("garages").doc("garage_alice").set(validGarage(OWNER_UID, "PENDING"));
  });

  const unverifiedDb = testEnv.authenticatedContext("spoof_2", {
    email: "amosanand871@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(
    unverifiedDb.collection("garages").doc("garage_alice").update({
      registrationStatus: "ACTIVE",
      updatedAt: nowPast(),
    })
  );

  const secondaryAdminDb = testEnv.authenticatedContext("admin_secondary", {
    email: "amosanand871@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    secondaryAdminDb.collection("garages").doc("garage_alice").update({
      registrationStatus: "ACTIVE",
      updatedAt: nowPast(),
    })
  );
});

test("Active garage owner can create STAFF invite with future expiry", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("garages").doc("garage_alice").set(validGarage(OWNER_UID, "ACTIVE"));
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  await assertSucceeds(
    ownerDb.collection("garageInvitations").doc("inv_1").set({
      garageId: "garage_alice",
      invitedBy: OWNER_UID,
      invitedContact: "advisor@garage.example",
      assignedRole: "STAFF",
      invitationStatus: "PENDING",
      createdAt: nowPast(),
      expiresAt: futureDays(7),
    })
  );
});

test("Admin can suspend garage with reason and cannot delete garages or users", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("garages").doc("garage_alice").set(validGarage(OWNER_UID, "ACTIVE"));
    await db.collection("users").doc(OWNER_UID).set(validUser(OWNER_UID, "garage_alice", "OWNER"));
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("garages").doc("garage_alice").update({
      registrationStatus: "SUSPENDED",
      rejectionReason: "Pending compliance check",
      adminNotes: "Contacted owner",
      updatedAt: nowPast(),
    })
  );
  await assertFails(adminDb.collection("garages").doc("garage_alice").delete());
  await assertFails(adminDb.collection("users").doc(OWNER_UID).delete());

  // Admin can suspend user active flag without modifying role or garageId
  await assertSucceeds(
    adminDb.collection("users").doc(OWNER_UID).update({
      active: false,
      adminNotes: "Temporarily suspended",
      updatedAt: nowPast(),
    })
  );
  await assertFails(
    adminDb.collection("users").doc(OWNER_UID).update({
      garageId: "garage_other",
      updatedAt: nowPast(),
    })
  );
});

test("Only Admin can write plans/settings/subscriptions/announcements; payments are backend-only", async () => {
  const ts = nowPast();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const settingsPayload = {
    platformName: "GarageFlow",
    supportEmail: "support@garageflow.app",
    supportPhone: "+919000000000",
    defaultPlanName: "Free Trial",
    defaultTrialDays: 14,
    notificationsEnabled: true,
    maintenanceMode: false,
    termsUrl: "https://garageflow.app/terms",
    privacyUrl: "https://garageflow.app/privacy",
    policyNote: "Standard SaaS terms",
    updatedAt: ts,
  };
  await assertFails(ownerDb.collection("platformSettings").doc("global").set(settingsPayload));
  await assertSucceeds(adminDb.collection("platformSettings").doc("global").set(settingsPayload));

  const planPayload = {
    planName: "Professional",
    monthlyPrice: 1999,
    yearlyPrice: 19990,
    currency: "INR",
    trialDays: 14,
    maxBranches: 3,
    maxStaff: 10,
    maxMechanics: 15,
    maxHelpers: 10,
    storageLimitMb: 5120,
    features: ["RBAC", "Job Cards", "Analytics"],
    active: true,
    createdAt: ts,
    updatedAt: ts,
  };
  await assertFails(ownerDb.collection("subscriptionPlans").doc("plan_pro").set(planPayload));
  await assertSucceeds(adminDb.collection("subscriptionPlans").doc("plan_pro").set(planPayload));

  // Even Admin client CANNOT fabricate or mark a payment SUCCEEDED
  const paymentPayload = {
    garageId: "garage_alice",
    garageName: "Apex Precision Auto",
    ownerId: OWNER_UID,
    ownerName: "Alice",
    planName: "Professional",
    amount: 1999,
    currency: "INR",
    paymentMethod: "UPI",
    transactionRef: "TXN_FAKE",
    paymentStatus: "SUCCEEDED",
    note: "",
    createdAt: ts,
  };
  await assertFails(ownerDb.collection("platformPayments").doc("pay_1").set(paymentPayload));
  await assertFails(adminDb.collection("platformPayments").doc("pay_1").set(paymentPayload));

  // Platform analytics is Admin read-only, no client writes
  await assertFails(ownerDb.collection("platformAnalytics").doc("current").get());
  await assertSucceeds(adminDb.collection("platformAnalytics").doc("current").get());
  await assertFails(adminDb.collection("platformAnalytics").doc("current").set({
    totalCollectedRevenue: 999999,
    monthlyRecurringRevenue: 10000,
    yearlyRecurringRevenue: 120000,
    updatedAt: ts,
  }));

  // Announcements must start queued for backend FCM
  const annPayload = {
    title: "Maintenance Window",
    message: "Scheduled update this Sunday 02:00 UTC.",
    type: "MAINTENANCE",
    targetAudience: "ALL_GARAGES",
    targetPlanName: "",
    deliveryMode: "IMMEDIATE",
    deliveryStatus: "QUEUED_FOR_BACKEND",
    createdBy: ADMIN_UID,
    createdAt: ts,
  };
  await assertFails(ownerDb.collection("platformAnnouncements").doc("ann_1").set(annPayload));
  await assertSucceeds(adminDb.collection("platformAnnouncements").doc("ann_1").set(annPayload));
});

test("Support ticket lifecycle enforces owner isolation and Admin triage", async () => {
  const ts = nowPast();
  const aliceDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_OWNER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const ticketPayload = {
    garageId: "garage_alice",
    garageName: "Apex Precision Auto",
    submittedByUid: OWNER_UID,
    submittedByName: "Alice Sharma",
    submittedByRole: "OWNER",
    subject: "Cannot invite mechanic",
    message: "Need help troubleshooting invite link.",
    priority: "HIGH",
    status: "OPEN",
    assignedTo: "",
    internalNotes: "",
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(aliceDb.collection("supportTickets").doc("t_1").set(ticketPayload));
  await assertFails(bobDb.collection("supportTickets").doc("t_1").get());
  await assertFails(aliceDb.collection("supportTickets").doc("t_1").update({
    status: "CLOSED",
    updatedAt: nowPast(),
  }));
  await assertSucceeds(adminDb.collection("supportTickets").doc("t_1").update({
    status: "IN_PROGRESS",
    assignedTo: "Support Desk",
    internalNotes: "Checking logs",
    updatedAt: nowPast(),
  }));
  await assertSucceeds(adminDb.collection("supportTickets").doc("t_1").collection("replies").doc("r_1").set({
    authorUid: ADMIN_UID,
    authorName: "Platform Admin",
    authorRole: "ADMIN",
    body: "We are reviewing your invitation now.",
    createdAt: nowPast(),
  }));
  await assertSucceeds(aliceDb.collection("supportTickets").doc("t_1").collection("replies").doc("r_1").get());
});

test("Prompt 05 Owner operational subcollections enforce tenant isolation and validation", async () => {
  const ts = nowPast();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("garages").doc("garage_alice").set(validGarage(OWNER_UID, "ACTIVE"));
    await ctx.firestore().collection("garages").doc("garage_bob").set(validGarage(OTHER_OWNER_UID, "ACTIVE"));
  });

  const aliceDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_OWNER_UID).firestore();

  // Owner can create branch, customer, jobCard, invoice, expense, preference in own garage
  await assertSucceeds(aliceDb.collection("garages").doc("garage_alice").collection("branches").doc("b_1").set({
    name: "Main Branch",
    code: "MAIN",
    active: true,
    updatedAt: ts,
  }));
  await assertSucceeds(aliceDb.collection("garages").doc("garage_alice").collection("customers").doc("c_1").set({
    fullName: "Ravi Kumar",
    phone: "+919876543210",
    updatedAt: ts,
  }));
  await assertSucceeds(aliceDb.collection("garages").doc("garage_alice").collection("jobCards").doc("j_1").set({
    status: "IN_PROGRESS",
    estimatedTotal: 3500,
    updatedAt: ts,
  }));
  await assertFails(aliceDb.collection("garages").doc("garage_alice").collection("jobCards").doc("j_bad").set({
    status: "UNKNOWN_STATUS",
    estimatedTotal: 3500,
    updatedAt: ts,
  }));
  await assertFails(aliceDb.collection("garages").doc("garage_alice").collection("invoices").doc("i_overpay").set({
    grandTotal: 1000,
    collectedAmount: 1500,
    paymentStatus: "PAID",
    updatedAt: ts,
  }));
  await assertSucceeds(aliceDb.collection("garages").doc("garage_alice").collection("invoices").doc("i_1").set({
    grandTotal: 1000,
    collectedAmount: 500,
    paymentStatus: "PARTIAL",
    updatedAt: ts,
  }));
  await assertFails(aliceDb.collection("garages").doc("garage_alice").collection("expenses").doc("e_zero").set({
    amount: 0,
    createdAt: ts,
  }));
  await assertSucceeds(aliceDb.collection("garages").doc("garage_alice").collection("expenses").doc("e_1").set({
    amount: 450,
    createdAt: ts,
  }));

  // Cross-garage owner is completely denied
  await assertFails(bobDb.collection("garages").doc("garage_alice").collection("customers").get());
  await assertFails(bobDb.collection("garages").doc("garage_alice").collection("invoices").get());
  await assertFails(bobDb.collection("garages").doc("garage_alice").collection("branches").doc("b_1").get());
});

test("Prompt 06 Customer RBAC, soft archive, notes, follow-ups, and communicationLogs", async () => {
  const ts = nowPast();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("garages").doc("garage_alice").set(validGarage(OWNER_UID, "ACTIVE"));
    await db.collection("garages").doc("garage_bob").set(validGarage(OTHER_OWNER_UID, "ACTIVE"));
    await db.collection("garages").doc("garage_alice").collection("members").doc(STAFF_UID).set(
      validMember(STAFF_UID, "STAFF", [
        "customer.view",
        "customer.create",
        "customer.notes.manage",
        "customer.communication",
      ])
    );
    await db.collection("garages").doc("garage_alice").collection("members").doc("mech_only").set(
      validMember("mech_only", "MECHANIC", ["jobcard.view", "vehicle.view"])
    );
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const staffDb = testEnv.authenticatedContext(STAFF_UID).firestore();
  const mechDb = testEnv.authenticatedContext("mech_only").firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_OWNER_UID).firestore();

  // Authorized staff can create and view customer in own garage
  await assertSucceeds(
    staffDb.collection("garages").doc("garage_alice").collection("customers").doc("c_10").set({
      customerCode: "CUST-10",
      fullName: "Rahul Kumar",
      phone: "+919876543210",
      normalizedMobile: "+919876543210",
      customerStatus: "ACTIVE",
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    staffDb.collection("garages").doc("garage_alice").collection("customers").doc("c_10").get()
  );

  // Staff WITHOUT customer.update cannot edit customer
  await assertFails(
    staffDb.collection("garages").doc("garage_alice").collection("customers").doc("c_10").update({
      fullName: "Unauthorized Edit",
      updatedAt: nowPast(),
    })
  );

  // Mechanic WITHOUT customer.view is denied customer reads
  await assertFails(
    mechDb.collection("garages").doc("garage_alice").collection("customers").doc("c_10").get()
  );

  // Hard deletes are blocked even for Owner (must archive via customerStatus)
  await assertFails(
    ownerDb.collection("garages").doc("garage_alice").collection("customers").doc("c_10").delete()
  );
  await assertSucceeds(
    ownerDb.collection("garages").doc("garage_alice").collection("customers").doc("c_10").update({
      customerStatus: "ARCHIVED",
      updatedAt: nowPast(),
    })
  );

  // Authorized staff can add notes, follow-ups, and append-only communicationLogs
  await assertSucceeds(
    staffDb.collection("garages").doc("garage_alice").collection("customers").doc("c_10").collection("notes").doc("n_1").set({
      content: "Prefers morning service slot.",
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    staffDb.collection("garages").doc("garage_alice").collection("customers").doc("c_10").collection("followUps").doc("f_1").set({
      title: "Call before replacing brake pads",
      completed: false,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    staffDb.collection("garages").doc("garage_alice").collection("customers").doc("c_10").collection("communicationLogs").doc("cl_1").set({
      channel: "WHATSAPP",
      deliveryState: "OPENED_IN_APP",
      actorUid: STAFF_UID,
      createdAt: ts,
    })
  );
  // Communication logs are append-only (no update/delete)
  await assertFails(
    ownerDb.collection("garages").doc("garage_alice").collection("customers").doc("c_10").collection("communicationLogs").doc("cl_1").delete()
  );

  // Cross-garage owner cannot read customer subcollections
  await assertFails(
    bobDb.collection("garages").doc("garage_alice").collection("customers").doc("c_10").collection("notes").get()
  );
});

test("Prompt 07 Vehicle RBAC, soft archive, check-ins, append-only inspections & odometer history", async () => {
  const ts = nowPast();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("garages").doc("garage_alice").set(validGarage(OWNER_UID, "ACTIVE"));
    await db.collection("garages").doc("garage_bob").set(validGarage(OTHER_OWNER_UID, "ACTIVE"));
    await db.collection("garages").doc("garage_alice").collection("members").doc(STAFF_UID).set(
      validMember(STAFF_UID, "STAFF", [
        "vehicle.view",
        "vehicle.create",
        "vehicle.checkin",
        "vehicle.history.view",
      ])
    );
    await db.collection("garages").doc("garage_alice").collection("members").doc("helper_only").set(
      validMember("helper_only", "HELPER", ["jobcard.view"])
    );
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const staffDb = testEnv.authenticatedContext(STAFF_UID).firestore();
  const helperDb = testEnv.authenticatedContext("helper_only").firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_OWNER_UID).firestore();

  // Authorized staff can register & read vehicle
  await assertSucceeds(
    staffDb.collection("garages").doc("garage_alice").collection("vehicles").doc("v_1").set({
      regNumber: "KA 01 AB 1234",
      normalizedRegistrationNumber: "KA01AB1234",
      makeModel: "Hyundai i20",
      vehicleStatus: "ACTIVE",
      odometer: 12000,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    staffDb.collection("garages").doc("garage_alice").collection("vehicles").doc("v_1").get()
  );

  // Staff WITHOUT vehicle.update cannot modify vehicle details
  await assertFails(
    staffDb.collection("garages").doc("garage_alice").collection("vehicles").doc("v_1").update({
      regNumber: "KA 01 AB 1234",
      makeModel: "Tampered Model",
      updatedAt: nowPast(),
    })
  );

  // Helper WITHOUT vehicle.view cannot read vehicles
  await assertFails(
    helperDb.collection("garages").doc("garage_alice").collection("vehicles").doc("v_1").get()
  );

  // Hard delete blocked even for Owner; soft archive allowed
  await assertFails(
    ownerDb.collection("garages").doc("garage_alice").collection("vehicles").doc("v_1").delete()
  );
  await assertSucceeds(
    ownerDb.collection("garages").doc("garage_alice").collection("vehicles").doc("v_1").update({
      regNumber: "KA 01 AB 1234",
      makeModel: "Hyundai i20",
      vehicleStatus: "ARCHIVED",
      updatedAt: nowPast(),
    })
  );

  // Authorized staff can create check-in & append odometer history
  await assertSucceeds(
    staffDb.collection("garages").doc("garage_alice").collection("vehicleCheckIns").doc("ci_1").set({
      checkInRef: "CHK-ABC123",
      vehicleId: "v_1",
      vehicleReg: "KA 01 AB 1234",
      status: "CHECKED_IN",
      createdBy: STAFF_UID,
      updatedAt: ts,
    })
  );
  await assertFails(
    staffDb.collection("garages").doc("garage_alice").collection("vehicleCheckIns").doc("ci_bad").set({
      vehicleReg: "KA 01 AB 1234",
      status: "INVALID_STATE",
      createdBy: STAFF_UID,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    staffDb.collection("garages").doc("garage_alice").collection("vehicles").doc("v_1").collection("vehicleOdometerHistory").doc("o_1").set({
      vehicleId: "v_1",
      readingKm: 12500,
      recordedByUid: STAFF_UID,
      createdAt: ts,
    })
  );
  // Odometer history is append-only
  await assertFails(
    ownerDb.collection("garages").doc("garage_alice").collection("vehicles").doc("v_1").collection("vehicleOdometerHistory").doc("o_1").update({
      readingKm: 5000,
    })
  );

  // Staff WITHOUT vehicle.inspection cannot create inspection; Owner can; append-only
  await assertFails(
    staffDb.collection("garages").doc("garage_alice").collection("vehicles").doc("v_1").collection("vehicleInspections").doc("ins_staff").set({
      vehicleId: "v_1",
      odometerReading: 12500,
      inspectedByUid: STAFF_UID,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    ownerDb.collection("garages").doc("garage_alice").collection("vehicles").doc("v_1").collection("vehicleInspections").doc("ins_1").set({
      vehicleId: "v_1",
      odometerReading: 12500,
      inspectedByUid: OWNER_UID,
      createdAt: ts,
    })
  );
  await assertFails(
    ownerDb.collection("garages").doc("garage_alice").collection("vehicles").doc("v_1").collection("vehicleInspections").doc("ins_1").delete()
  );

  // Cross-garage owner cannot read vehicle check-ins or inspections
  await assertFails(
    bobDb.collection("garages").doc("garage_alice").collection("vehicleCheckIns").get()
  );
  await assertFails(
    bobDb.collection("garages").doc("garage_alice").collection("vehicles").doc("v_1").collection("vehicleInspections").get()
  );
});

test("Prompt 08 Job Card atomic counters, mechanic scoping, append-only revisions/approvals/QC, and parts RBAC", async () => {
  const ts = nowPast();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("garages").doc("garage_alice").set(validGarage(OWNER_UID, "ACTIVE"));
    await db.collection("garages").doc("garage_bob").set(validGarage(OTHER_OWNER_UID, "ACTIVE"));
    await db.collection("garages").doc("garage_alice").collection("members").doc(STAFF_UID).set(
      validMember(STAFF_UID, "STAFF", [
        "jobcard.view",
        "jobcard.create",
        "jobcard.update",
        "jobcard.inspect",
        "jobcard.estimate.create",
        "jobcard.status.update",
      ])
    );
    await db.collection("garages").doc("garage_alice").collection("members").doc("mech_assigned").set(
      validMember("mech_assigned", "MECHANIC", [
        "jobcard.view",
        "jobcard.update",
        "jobcard.inspect",
        "jobcard.status.update",
        "jobcard.complete",
        "inventory.view",
      ])
    );
    await db.collection("garages").doc("garage_alice").collection("members").doc("mech_other").set(
      validMember("mech_other", "MECHANIC", ["jobcard.view", "jobcard.update"])
    );
    await db.collection("garages").doc("garage_alice").collection("parts").doc("p_filter").set({
      partName: "Oil Filter",
      quantity: 10,
      unitCost: 250,
      updatedAt: ts,
    });
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const staffDb = testEnv.authenticatedContext(STAFF_UID).firestore();
  const mechAssignedDb = testEnv.authenticatedContext("mech_assigned").firestore();
  const mechOtherDb = testEnv.authenticatedContext("mech_other").firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_OWNER_UID).firestore();

  // Atomic counter strictly increments by +1
  await assertSucceeds(
    staffDb.collection("garages").doc("garage_alice").collection("counters").doc("jobCards_2026").set({
      sequence: 1,
      updatedAt: ts,
    })
  );
  await assertFails(
    staffDb.collection("garages").doc("garage_alice").collection("counters").doc("jobCards_2026").update({
      sequence: 5,
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    staffDb.collection("garages").doc("garage_alice").collection("counters").doc("jobCards_2026").update({
      sequence: 2,
      updatedAt: nowPast(),
    })
  );

  // Staff creates job card assigned to mech_assigned
  const jcRefAlice = "garages/garage_alice/jobCards/jc_1";
  await assertSucceeds(
    staffDb.doc(jcRefAlice).set({
      jobCardNumber: "GF-2026-000001",
      vehicleReg: "KA01AB1234",
      assignedMechanicIds: ["mech_assigned"],
      assignedHelperIds: [],
      status: "CHECKED_IN",
      estimatedTotal: 0,
      qualityCheckPassed: false,
      updatedAt: ts,
    })
  );

  // Assigned mechanic can read job card; unassigned mechanic & cross-garage owner cannot
  await assertSucceeds(mechAssignedDb.doc(jcRefAlice).get());
  await assertFails(mechOtherDb.doc(jcRefAlice).get());
  await assertFails(bobDb.doc(jcRefAlice).get());

  // Assigned mechanic CANNOT read garage invoices without invoice.view
  await assertFails(mechAssignedDb.collection("garages").doc("garage_alice").collection("invoices").get());

  // Staff WITHOUT jobcard.estimate.approve cannot approve estimate or pass quality check or cancel
  await assertFails(staffDb.doc(jcRefAlice).update({ estimateApprovalStatus: "APPROVED", updatedAt: nowPast() }));
  await assertFails(staffDb.doc(jcRefAlice).update({ qualityCheckPassed: true, updatedAt: nowPast() }));
  await assertFails(staffDb.doc(jcRefAlice).update({ status: "CANCELLED", updatedAt: nowPast() }));

  // Append-only estimate revision (cannot silently overwrite)
  await assertSucceeds(
    staffDb.doc(`${jcRefAlice}/estimates/est_1`).set({
      jobCardId: "jc_1",
      revisionNumber: 1,
      grandTotal: 2950,
      createdByUid: STAFF_UID,
      createdAt: ts,
    })
  );
  await assertFails(
    ownerDb.doc(`${jcRefAlice}/estimates/est_1`).update({ grandTotal: 5000 })
  );

  // Owner records approval & QC (append-only)
  await assertSucceeds(
    ownerDb.doc(`${jcRefAlice}/approvalRecords/app_1`).set({
      jobCardId: "jc_1",
      decision: "APPROVED",
      recordedByUid: OWNER_UID,
      createdAt: ts,
    })
  );
  await assertFails(
    staffDb.doc(`${jcRefAlice}/approvalRecords/app_bad`).set({
      jobCardId: "jc_1",
      decision: "APPROVED",
      recordedByUid: STAFF_UID,
      createdAt: ts,
    })
  );
  await assertSucceeds(
    ownerDb.doc(`${jcRefAlice}/qualityChecks/qc_1`).set({
      jobCardId: "jc_1",
      passed: true,
      checkedByUid: OWNER_UID,
      createdAt: ts,
    })
  );

  // Mechanic can request a spare part (status PENDING) but CANNOT deduct inventory or issue parts directly
  await assertSucceeds(
    mechAssignedDb.doc(`${jcRefAlice}/partRequests/pr_1`).set({
      jobCardId: "jc_1",
      partId: "p_filter",
      partName: "Oil Filter",
      requestedQty: 1,
      status: "PENDING",
      requestedByUid: "mech_assigned",
      updatedAt: ts,
    })
  );
  await assertFails(
    mechAssignedDb.doc(`${jcRefAlice}/partRequests/pr_1`).update({
      status: "ISSUED",
      updatedAt: nowPast(),
    })
  );
  await assertFails(
    mechAssignedDb.collection("garages").doc("garage_alice").collection("parts").doc("p_filter").update({
      quantity: 9,
      updatedAt: nowPast(),
    })
  );
  // Owner CAN issue the part request and update stock
  await assertSucceeds(
    ownerDb.doc(`${jcRefAlice}/partRequests/pr_1`).update({
      status: "ISSUED",
      issuedQty: 1,
      updatedAt: nowPast(),
    })
  );
  await assertFails(ownerDb.doc(jcRefAlice).delete());
});

test("Prompt 09 Service Management RBAC, isolation, code uniqueness, pricing & immutable history", async () => {
  const ts = nowPast();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc("garages/garage_alice").set({
      ownerId: OWNER_UID,
      garageName: "Apex Motors",
      garageType: "BOTH",
      contactNumber: "9876543210",
      address: "10 MG Road",
      city: "Bengaluru",
      state: "KA",
      pinCode: "560001",
      registrationStatus: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.doc(`garages/garage_alice/members/${STAFF_UID}`).set({
      uid: STAFF_UID,
      role: "STAFF",
      active: true,
      permissions: ["service.view", "jobcard.view", "jobcard.create"],
      updatedAt: ts,
    });
    await db.doc("garages/garage_alice/members/mech_srv").set({
      uid: "mech_srv",
      role: "MECHANIC",
      active: true,
      permissions: ["service.view", "jobcard.view"],
      updatedAt: ts,
    });
    await db.doc("garages/garage_alice/preferences/ownerDashboard").set({
      gstEnabled: true,
      gstRatePercent: 18,
      updatedAt: ts,
    });
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const staffDb = testEnv.authenticatedContext(STAFF_UID).firestore();
  const mechDb = testEnv.authenticatedContext("mech_srv").firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_OWNER_UID).firestore();

  // Owner creates category, unique code reservation, service, and price history
  await assertSucceeds(
    ownerDb.doc("garages/garage_alice/serviceCategories/cat_oil").set({
      garageId: "garage_alice",
      name: "Oil Change",
      active: true,
      archived: false,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    ownerDb.doc("garages/garage_alice/serviceCodeIndex/OIL_001").set({
      serviceId: "srv_oil_1",
      code: "OIL-001",
      updatedAt: ts,
    })
  );
  // Duplicate code creation fails (already exists and caller cannot overwrite different serviceId)
  await assertFails(
    ownerDb.doc("garages/garage_alice/serviceCodeIndex/OIL_001").set({
      serviceId: "srv_oil_2",
      code: "OIL-001",
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    ownerDb.doc("garages/garage_alice/services/srv_oil_1").set({
      garageId: "garage_alice",
      name: "Synthetic Oil Change",
      code: "OIL-001",
      categoryId: "cat_oil",
      labourCharge: 650,
      estimatedDurationMinutes: 45,
      active: true,
      archived: false,
      usageCount: 0,
      updatedAt: ts,
    })
  );
  // Cross-garage owner cannot read or write garage_alice services
  await assertFails(bobDb.doc("garages/garage_alice/services/srv_oil_1").get());
  await assertFails(bobDb.doc("garages/garage_alice/services/srv_oil_1").update({ labourCharge: 100, updatedAt: nowPast() }));

  // Staff & Mechanic CAN read services and garage tax preference (read-only)
  await assertSucceeds(staffDb.doc("garages/garage_alice/services/srv_oil_1").get());
  await assertSucceeds(mechDb.doc("garages/garage_alice/services/srv_oil_1").get());
  await assertSucceeds(staffDb.doc("garages/garage_alice/preferences/ownerDashboard").get());

  // Staff WITHOUT service.price.manage CANNOT modify labour price or write preferences
  await assertFails(staffDb.doc("garages/garage_alice/services/srv_oil_1").update({ labourCharge: 200, updatedAt: nowPast() }));
  await assertFails(staffDb.doc("garages/garage_alice/services/srv_oil_1").delete());
  await assertFails(ownerDb.doc("garages/garage_alice/services/srv_oil_1").delete());
  await assertFails(staffDb.doc("garages/garage_alice/preferences/ownerDashboard").update({ gstRatePercent: 5, updatedAt: nowPast() }));

  // Staff WITH jobcard.create CAN increment usageCount when selecting service on job card
  await assertSucceeds(
    staffDb.doc("garages/garage_alice/services/srv_oil_1").update({ usageCount: 1, updatedAt: nowPast() })
  );

  // Package validation: reject negative or price > individualServicesTotal
  await assertFails(
    ownerDb.doc("garages/garage_alice/servicePackages/pkg_bad").set({
      garageId: "garage_alice",
      name: "Bad Package",
      individualServicesTotal: 500,
      discountAmount: 0,
      packagePrice: 800,
      active: true,
      archived: false,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    ownerDb.doc("garages/garage_alice/servicePackages/pkg_ok").set({
      garageId: "garage_alice",
      name: "Basic Service Package",
      individualServicesTotal: 1000,
      discountAmount: 150,
      packagePrice: 850,
      active: true,
      archived: false,
      updatedAt: ts,
    })
  );

  // Price history is append-only (cannot update or delete)
  await assertSucceeds(
    ownerDb.doc("garages/garage_alice/servicePriceHistory/hist_1").set({
      garageId: "garage_alice",
      serviceId: "srv_oil_1",
      oldPrice: 650,
      newPrice: 750,
      changedByUid: OWNER_UID,
      createdAt: ts,
    })
  );
  await assertFails(ownerDb.doc("garages/garage_alice/servicePriceHistory/hist_1").update({ newPrice: 999 }));
  await assertFails(ownerDb.doc("garages/garage_alice/servicePriceHistory/hist_1").delete());
  await assertFails(staffDb.doc("garages/garage_alice/servicePriceHistory/hist_2").set({
    garageId: "garage_alice",
    serviceId: "srv_oil_1",
    oldPrice: 650,
    newPrice: 500,
    changedByUid: STAFF_UID,
    createdAt: ts,
  }));
});

