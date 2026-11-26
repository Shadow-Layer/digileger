import { readFile } from "node:fs/promises";
import { after, before, beforeEach, test } from "node:test";
import assert from "node:assert/strict";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import { deleteDoc, doc, getDoc, setDoc, updateDoc } from "firebase/firestore";

const projectId = "demo-digileger";
let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId,
    firestore: {
      rules: await readFile("firebase/firestore.rules", "utf8"),
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  await testEnv?.cleanup();
});

async function seedWorkspace(workspaceId, members = {}, providerGrants = {}) {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    for (const [uid, membership] of Object.entries(members)) {
      await setDoc(doc(db, "workspaces", workspaceId, "members", uid), membership);
    }
    for (const [uid, grant] of Object.entries(providerGrants)) {
      await setDoc(doc(db, "workspaces", workspaceId, "provider_grants", uid), grant);
    }
  });
}

function operation(workspaceId, operationId = "op-1") {
  return {
    operationId,
    workspaceId,
    payload: "digileger-entry-v2\nrecord-1",
  };
}

test("unauthenticated clients cannot read or create synchronization operations", async () => {
  await seedWorkspace("workspace-a", { alice: { role: "owner" } });
  const db = testEnv.unauthenticatedContext().firestore();
  const ref = doc(db, "workspaces", "workspace-a", "sync_operations", "op-1");

  await assertFails(getDoc(ref));
  await assertFails(setDoc(ref, operation("workspace-a")));
});

test("a workspace member can create and read a valid operation but cannot change it", async () => {
  await seedWorkspace("workspace-a", { alice: { role: "owner" } });
  const db = testEnv.authenticatedContext("alice").firestore();
  const ref = doc(db, "workspaces", "workspace-a", "sync_operations", "op-1");

  await assertSucceeds(setDoc(ref, operation("workspace-a")));
  await assertSucceeds(getDoc(ref));
  await assertFails(updateDoc(ref, { payload: "changed" }));
  await assertFails(deleteDoc(ref));
});

test("membership in one workspace does not grant access to another workspace", async () => {
  await seedWorkspace("workspace-a", { alice: { role: "member" } });
  const db = testEnv.authenticatedContext("alice").firestore();
  const ref = doc(db, "workspaces", "workspace-b", "sync_operations", "op-1");

  await assertFails(getDoc(ref));
  await assertFails(setDoc(ref, operation("workspace-b")));
});

test("unknown workspace roles do not grant synchronization access", async () => {
  await seedWorkspace("workspace-a", { alice: { role: "viewer" } });
  const db = testEnv.authenticatedContext("alice").firestore();
  const ref = doc(db, "workspaces", "workspace-a", "sync_operations", "op-1");

  await assertFails(getDoc(ref));
  await assertFails(setDoc(ref, operation("workspace-a")));
});

test("clients cannot create or modify memberships and provider grants", async () => {
  await seedWorkspace(
    "workspace-a",
    { alice: { role: "owner" } },
    { "provider-1": { status: "approved", permissions: ["read", "write"] } },
  );
  const db = testEnv.authenticatedContext("alice").firestore();

  await assertFails(
    setDoc(doc(db, "workspaces", "workspace-a", "members", "mallory"), {
      role: "owner",
    }),
  );
  await assertFails(
    updateDoc(doc(db, "workspaces", "workspace-a", "members", "alice"), {
      role: "owner",
    }),
  );
  await assertFails(
    setDoc(doc(db, "workspaces", "workspace-a", "provider_grants", "provider-1"), {
      status: "approved",
      permissions: ["read", "write"],
    }),
  );
  await assertFails(
    updateDoc(doc(db, "workspaces", "workspace-a", "provider_grants", "provider-1"), {
      status: "revoked",
    }),
  );
});

test("a customer-approved provider grant applies only to its workspace and permissions", async () => {
  await seedWorkspace(
    "workspace-a",
    {},
    {
      provider: { status: "approved", permissions: ["read", "write"] },
      "read-only-provider": { status: "approved", permissions: ["read"] },
      "revoked-provider": { status: "revoked", permissions: ["read", "write"] },
    },
  );
  const providerDb = testEnv.authenticatedContext("provider").firestore();
  const operationRef = doc(providerDb, "workspaces", "workspace-a", "sync_operations", "op-1");
  await assertSucceeds(setDoc(operationRef, operation("workspace-a")));
  await assertSucceeds(getDoc(operationRef));
  await assertFails(
    getDoc(doc(providerDb, "workspaces", "workspace-b", "sync_operations", "op-1")),
  );
  await assertFails(
    setDoc(
      doc(providerDb, "workspaces", "workspace-b", "sync_operations", "op-2"),
      operation("workspace-b", "op-2"),
    ),
  );

  const readOnlyDb = testEnv.authenticatedContext("read-only-provider").firestore();
  await assertFails(
    setDoc(
      doc(readOnlyDb, "workspaces", "workspace-a", "sync_operations", "op-2"),
      operation("workspace-a", "op-2"),
    ),
  );
  await assertSucceeds(getDoc(doc(readOnlyDb, "workspaces", "workspace-a", "sync_operations", "op-1")));

  const revokedDb = testEnv.authenticatedContext("revoked-provider").firestore();
  await assertFails(getDoc(doc(revokedDb, "workspaces", "workspace-a", "sync_operations", "op-1")));
  await assertFails(
    setDoc(
      doc(revokedDb, "workspaces", "workspace-a", "sync_operations", "op-3"),
      operation("workspace-a", "op-3"),
    ),
  );
});

test("operation identity and workspace fields must match the Firestore path", async () => {
  await seedWorkspace("workspace-a", { alice: { role: "owner" } });
  const db = testEnv.authenticatedContext("alice").firestore();
  const ref = doc(db, "workspaces", "workspace-a", "sync_operations", "op-1");

  await assertFails(setDoc(ref, { ...operation("workspace-a"), operationId: "op-2" }));
  await assertFails(setDoc(ref, { ...operation("workspace-b"), operationId: "op-1" }));
  await assertFails(setDoc(ref, { ...operation("workspace-a"), unexpected: true }));
});
