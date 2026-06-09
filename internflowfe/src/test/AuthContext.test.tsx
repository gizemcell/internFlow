/**
 * Unit tests for AuthContext / auth flow.
 *
 * Tests:
 *  - login() stores token + session in localStorage
 *  - login() propagates backend error correctly
 *  - logout() clears localStorage and resets state
 *  - session is restored from localStorage on mount
 *  - magicLogin() stores token in localStorage
 *
 * Dependencies: vitest, @testing-library/react, jsdom (all already in package.json)
 * Run with:  npm test
 */

import { describe, it, expect, beforeEach, afterEach, vi } from "vitest";
import { renderHook, act, waitFor } from "@testing-library/react";
import React from "react";
import { AuthProvider, useAuth } from "@/contexts/AuthContext";

// ── Mock authApi so we never hit a real server ───────────────────────────────

vi.mock("@/api/authApi", () => ({
  authApi: {
    login: vi.fn(),
    magicLogin: vi.fn(),
  },
  // re-export type helpers that the context file imports
}));

import { authApi } from "@/api/authApi";

// ── Shared test data ─────────────────────────────────────────────────────────

const STUDENT_RESPONSE = {
  userId: "aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee",
  email: "student@hacettepe.edu.tr",
  fullName: "Ali Yilmaz",
  role: "STUDENT" as const,
  studentId: 21011001,
  token: "header.payload.signature",
};

const COORDINATOR_RESPONSE = {
  userId: "11111111-2222-3333-4444-555555555555",
  email: "coord@hacettepe.edu.tr",
  fullName: "Mehmet Demir",
  role: "COORDINATOR" as const,
  studentId: undefined,
  token: "coord.jwt.token",
};

const wrapper = ({ children }: { children: React.ReactNode }) => (
  <AuthProvider>{children}</AuthProvider>
);

// ── Helpers ──────────────────────────────────────────────────────────────────

function getStoredSession() {
  const raw = localStorage.getItem("user_session");
  return raw ? JSON.parse(raw) : null;
}

// ─────────────────────────────────────────────────────────────────────────────

describe("AuthContext – login()", () => {
  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
  });

  afterEach(() => {
    localStorage.clear();
  });

  it("stores JWT token in localStorage after successful login", async () => {
    (authApi.login as ReturnType<typeof vi.fn>).mockResolvedValueOnce(STUDENT_RESPONSE);

    const { result } = renderHook(() => useAuth(), { wrapper });

    await act(async () => {
      await result.current.login("student@hacettepe.edu.tr", "pass");
    });

    const session = getStoredSession();
    expect(session).not.toBeNull();
    expect(session.token).toBe("header.payload.signature");
  });

  it("sets role to lowercase after successful login", async () => {
    (authApi.login as ReturnType<typeof vi.fn>).mockResolvedValueOnce(STUDENT_RESPONSE);

    const { result } = renderHook(() => useAuth(), { wrapper });

    await act(async () => {
      await result.current.login("student@hacettepe.edu.tr", "pass");
    });

    expect(result.current.role).toBe("student");
  });

  it("sets token state after successful login", async () => {
    (authApi.login as ReturnType<typeof vi.fn>).mockResolvedValueOnce(STUDENT_RESPONSE);

    const { result } = renderHook(() => useAuth(), { wrapper });

    await act(async () => {
      await result.current.login("student@hacettepe.edu.tr", "pass");
    });

    expect(result.current.token).toBe("header.payload.signature");
  });

  it("stores userId, fullName, role, studentId together with token in localStorage", async () => {
    (authApi.login as ReturnType<typeof vi.fn>).mockResolvedValueOnce(STUDENT_RESPONSE);

    const { result } = renderHook(() => useAuth(), { wrapper });

    await act(async () => {
      await result.current.login("student@hacettepe.edu.tr", "pass");
    });

    const session = getStoredSession();
    expect(session.userId).toBe(STUDENT_RESPONSE.userId);
    expect(session.fullName).toBe("Ali Yilmaz");
    expect(session.role).toBe("student");
    expect(session.studentId).toBe(21011001);
    expect(session.token).toBe("header.payload.signature");
  });

  it("does NOT store password in localStorage", async () => {
    (authApi.login as ReturnType<typeof vi.fn>).mockResolvedValueOnce(STUDENT_RESPONSE);

    const { result } = renderHook(() => useAuth(), { wrapper });

    await act(async () => {
      await result.current.login("student@hacettepe.edu.tr", "secretPass");
    });

    const session = getStoredSession();
    expect(session).not.toHaveProperty("password");
    // Also check the serialized string directly
    const raw = localStorage.getItem("user_session") ?? "";
    expect(raw).not.toContain("secretPass");
  });

  it("propagates error when backend rejects credentials", async () => {
    (authApi.login as ReturnType<typeof vi.fn>).mockRejectedValueOnce(
      new Error("Hatalı e-posta veya şifre!")
    );

    const { result } = renderHook(() => useAuth(), { wrapper });

    await expect(
      act(async () => {
        await result.current.login("student@hacettepe.edu.tr", "wrongPass");
      })
    ).rejects.toThrow("Hatalı e-posta veya şifre!");

    // Token must NOT be stored on failure
    expect(getStoredSession()).toBeNull();
  });

  it("coordinator login sets role to 'coordinator' (not 'student')", async () => {
    (authApi.login as ReturnType<typeof vi.fn>).mockResolvedValueOnce(COORDINATOR_RESPONSE);

    const { result } = renderHook(() => useAuth(), { wrapper });

    await act(async () => {
      await result.current.login("coord@hacettepe.edu.tr", "pass");
    });

    expect(result.current.role).toBe("coordinator");
  });
});

// ─────────────────────────────────────────────────────────────────────────────

describe("AuthContext – logout()", () => {
  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
  });

  it("clears localStorage on logout", async () => {
    (authApi.login as ReturnType<typeof vi.fn>).mockResolvedValueOnce(STUDENT_RESPONSE);

    const { result } = renderHook(() => useAuth(), { wrapper });

    await act(async () => {
      await result.current.login("student@hacettepe.edu.tr", "pass");
    });

    act(() => result.current.logout());

    expect(localStorage.getItem("user_session")).toBeNull();
  });

  it("resets token to null on logout", async () => {
    (authApi.login as ReturnType<typeof vi.fn>).mockResolvedValueOnce(STUDENT_RESPONSE);

    const { result } = renderHook(() => useAuth(), { wrapper });

    await act(async () => {
      await result.current.login("student@hacettepe.edu.tr", "pass");
    });

    act(() => result.current.logout());

    expect(result.current.token).toBeNull();
  });

  it("resets role to null on logout", async () => {
    (authApi.login as ReturnType<typeof vi.fn>).mockResolvedValueOnce(STUDENT_RESPONSE);

    const { result } = renderHook(() => useAuth(), { wrapper });

    await act(async () => {
      await result.current.login("student@hacettepe.edu.tr", "pass");
    });

    act(() => result.current.logout());

    expect(result.current.role).toBeNull();
  });
});

// ─────────────────────────────────────────────────────────────────────────────

describe("AuthContext – session restore from localStorage", () => {
  afterEach(() => localStorage.clear());

  it("restores token from localStorage on mount", async () => {
    localStorage.setItem(
      "user_session",
      JSON.stringify({
        userId: "aaaa",
        fullName: "Ali Yilmaz",
        role: "student",
        studentId: 21011001,
        token: "restored.jwt.token",
      })
    );

    const { result } = renderHook(() => useAuth(), { wrapper });

    await waitFor(() => {
      expect(result.current.token).toBe("restored.jwt.token");
    });
  });

  it("restores role from localStorage on mount", async () => {
    localStorage.setItem(
      "user_session",
      JSON.stringify({ userId: "aaaa", fullName: "x", role: "coordinator", token: "tok" })
    );

    const { result } = renderHook(() => useAuth(), { wrapper });

    await waitFor(() => {
      expect(result.current.role).toBe("coordinator");
    });
  });
});

// ─────────────────────────────────────────────────────────────────────────────

describe("AuthContext – magicLogin()", () => {
  beforeEach(() => {
    localStorage.clear();
    vi.clearAllMocks();
  });

  const SUPERVISOR_RESPONSE = {
    userId: "sup-uuid-1234",
    email:  "sup@company.com",
    fullName: "Jane Doe",
    role: "SUPERVISOR" as const,
    token: "magic.jwt.token",
  };

  it("stores token in localStorage after magic login", async () => {
    (authApi.magicLogin as ReturnType<typeof vi.fn>).mockResolvedValueOnce(SUPERVISOR_RESPONSE);

    const { result } = renderHook(() => useAuth(), { wrapper });

    await act(async () => {
      await result.current.magicLogin("some-uuid-magic-token");
    });

    const session = getStoredSession();
    expect(session.token).toBe("magic.jwt.token");
  });

  it("sets token state after magic login", async () => {
    (authApi.magicLogin as ReturnType<typeof vi.fn>).mockResolvedValueOnce(SUPERVISOR_RESPONSE);

    const { result } = renderHook(() => useAuth(), { wrapper });

    await act(async () => {
      await result.current.magicLogin("some-uuid-magic-token");
    });

    expect(result.current.token).toBe("magic.jwt.token");
  });

  it("sets role to 'supervisor' after magic login", async () => {
    (authApi.magicLogin as ReturnType<typeof vi.fn>).mockResolvedValueOnce(SUPERVISOR_RESPONSE);

    const { result } = renderHook(() => useAuth(), { wrapper });

    await act(async () => {
      await result.current.magicLogin("some-uuid-magic-token");
    });

    expect(result.current.role).toBe("supervisor");
  });

  it("propagates error when magic token is invalid/expired", async () => {
    (authApi.magicLogin as ReturnType<typeof vi.fn>).mockRejectedValueOnce(
      new Error("Geçersiz token")
    );

    const { result } = renderHook(() => useAuth(), { wrapper });

    await expect(
      act(async () => {
        await result.current.magicLogin("expired-or-invalid-token");
      })
    ).rejects.toThrow();

    expect(getStoredSession()).toBeNull();
  });
});
