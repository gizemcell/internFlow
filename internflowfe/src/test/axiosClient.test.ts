/**
 * Unit tests for axiosClient interceptor behaviour.
 *
 * Tests:
 *  - Request interceptor attaches Bearer token when session exists in localStorage
 *  - Request interceptor does NOT attach header when no session exists
 *  - Response interceptor removes localStorage session on HTTP 401
 *
 * Note: We cannot easily test the window.location.href redirect in jsdom,
 * but we verify localStorage is cleared.
 */

import { describe, it, expect, beforeEach, afterEach, vi } from "vitest";
import axios from "axios";

// ── We import axiosClient lazily to avoid module-level side-effects ───────────

describe("axiosClient – request interceptor", () => {
  beforeEach(() => localStorage.clear());
  afterEach(() => localStorage.clear());

  it("attaches Authorization header when token exists in localStorage", async () => {
    localStorage.setItem(
      "user_session",
      JSON.stringify({ token: "my.jwt.token" })
    );

    // Dynamically import AFTER localStorage is seeded so the module can read it
    const { default: client } = await import("@/api/axiosClient");

    // Fire the request interceptors manually
    const config = { headers: {} as Record<string, string> };
    // @ts-ignore – accessing private interceptors for testing
    const fulfilledInterceptor = client.interceptors.request.handlers[0]?.fulfilled;
    const result = fulfilledInterceptor ? await fulfilledInterceptor(config) : config;

    expect(result.headers?.["Authorization"]).toBe("Bearer my.jwt.token");
  });

  it("does NOT attach Authorization header when no session in localStorage", async () => {
    const { default: client } = await import("@/api/axiosClient");

    const config = { headers: {} as Record<string, string> };
    // @ts-ignore
    const fulfilledInterceptor = client.interceptors.request.handlers[0]?.fulfilled;
    const result = fulfilledInterceptor ? await fulfilledInterceptor(config) : config;

    expect(result.headers?.["Authorization"]).toBeUndefined();
  });

  it("does NOT attach Authorization header when session JSON is missing token field", async () => {
    localStorage.setItem(
      "user_session",
      JSON.stringify({ userId: "abc", role: "student" })
    );

    const { default: client } = await import("@/api/axiosClient");

    const config = { headers: {} as Record<string, string> };
    // @ts-ignore
    const fulfilledInterceptor = client.interceptors.request.handlers[0]?.fulfilled;
    const result = fulfilledInterceptor ? await fulfilledInterceptor(config) : config;

    expect(result.headers?.["Authorization"]).toBeUndefined();
  });
});

describe("axiosClient – response interceptor (401 handling)", () => {
  beforeEach(() => localStorage.clear());
  afterEach(() => localStorage.clear());

  it("removes user_session from localStorage on 401 response", async () => {
    localStorage.setItem("user_session", JSON.stringify({ token: "old.token" }));

    // Stub window.location.href setter to avoid jsdom navigation errors
    Object.defineProperty(window, "location", {
      writable: true,
      value: { href: "" },
    });

    const { default: client } = await import("@/api/axiosClient");

    // @ts-ignore
    const errorInterceptor = client.interceptors.response.handlers[0]?.rejected;

    const fakeError = {
      response: { status: 401 },
    };

    if (errorInterceptor) {
      try {
        await errorInterceptor(fakeError);
      } catch {
        // The interceptor re-throws, that is expected
      }
    }

    expect(localStorage.getItem("user_session")).toBeNull();
  });

  it("does NOT remove user_session for non-401 errors", async () => {
    localStorage.setItem("user_session", JSON.stringify({ token: "still.valid" }));

    const { default: client } = await import("@/api/axiosClient");

    // @ts-ignore
    const errorInterceptor = client.interceptors.response.handlers[0]?.rejected;

    const fakeError = {
      response: { status: 500 },
    };

    if (errorInterceptor) {
      try {
        await errorInterceptor(fakeError);
      } catch {
        // Expected re-throw
      }
    }

    expect(localStorage.getItem("user_session")).not.toBeNull();
  });
});
