// Cookies are scoped by host, not port. Give the V2 sandbox a separate namespace.
const prefix = process.env.AUTH_COOKIE_PREFIX || "oh";
if (!/^[A-Za-z0-9_]+$/.test(prefix)) throw new Error("Invalid AUTH_COOKIE_PREFIX.");
export const ACCESS_TOKEN_COOKIE = `${prefix}_access_token`;
export const REFRESH_TOKEN_COOKIE = `${prefix}_refresh_token`;
// Optimistic navigation hint only. Spring verifies every protected request.
export const SESSION_HINT_COOKIE = `${prefix}_session_hint`;
