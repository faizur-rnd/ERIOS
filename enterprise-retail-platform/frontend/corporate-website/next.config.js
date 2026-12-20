const path = require("path");

const explicitApiOrigin = (
  process.env.INTERNAL_API_URL ||
  process.env.NEXT_PUBLIC_API_URL ||
  ""
).replace(/\/api\/?$/, "");

const isPreviewContainer = Boolean(
  process.env.APPLET_ID ||
    process.env.CSP_HEADER_VALUE ||
    process.env.NGINX_PORT === "8080",
);

const apiBaseUrl = explicitApiOrigin || (isPreviewContainer ? "" : "http://localhost:8080");

const aiBaseUrl = (
  process.env.INTERNAL_AI_URL ||
  process.env.NEXT_PUBLIC_AI_URL ||
  (isPreviewContainer ? "" : "http://localhost:8001")
).replace(/\/$/, "");

/** @type {import('next').NextConfig} */
const nextConfig = {
  output: "standalone",
  outputFileTracingRoot: path.join(__dirname),
  reactStrictMode: true,
  distDir: process.env.NEXT_DIST_DIR || (process.env.NODE_ENV === "development" ? ".next-dev" : ".next"),
  experimental: {
    optimizePackageImports: ["lucide-react", "@radix-ui/react-icons"],
  },
  images: {
    remotePatterns: [
      { protocol: "http", hostname: "localhost" },
      { protocol: "https", hostname: "avatars.githubusercontent.com" },
      { protocol: "https", hostname: "lh3.googleusercontent.com" },
      { protocol: "https", hostname: "**.s3.amazonaws.com" },
      { protocol: "https", hostname: "**.cloudfront.net" },
      { protocol: "https", hostname: "images.unsplash.com" },
    ],
  },
  async rewrites() {
    const rules = [];
    if (apiBaseUrl) {
      rules.push(
        { source: "/api/auth/:path*", destination: `${apiBaseUrl}/api/auth/:path*` },
        { source: "/api/public/:path*", destination: `${apiBaseUrl}/api/public/:path*` },
        { source: "/api/cms/:path*", destination: `${apiBaseUrl}/api/cms/:path*` },
        { source: "/api/identity/:path*", destination: `${apiBaseUrl}/api/identity/:path*` },
        { source: "/api/tenants/:path*", destination: `${apiBaseUrl}/api/tenants/:path*` },
        { source: "/api/applications/:path*", destination: `${apiBaseUrl}/api/applications/:path*` },
        { source: "/api/grc/:path*", destination: `${apiBaseUrl}/api/grc/:path*` },
        { source: "/api/access-reviews/:path*", destination: `${apiBaseUrl}/api/access-reviews/:path*` },
        { source: "/api/billing/:path*", destination: `${apiBaseUrl}/api/billing/:path*` },
        { source: "/api/entitlements/:path*", destination: `${apiBaseUrl}/api/entitlements/:path*` },
        { source: "/api/analytics/:path*", destination: `${apiBaseUrl}/api/analytics/:path*` },
        { source: "/api/stores/:path*", destination: `${apiBaseUrl}/api/stores/:path*` },
        { source: "/api/feature-flags/:path*", destination: `${apiBaseUrl}/api/feature-flags/:path*` },
        { source: "/api/v1/content/:path*", destination: `${apiBaseUrl}/api/v1/content/:path*` },
      );
    }
    if (aiBaseUrl) {
      rules.push({ source: "/api/ai/:path*", destination: `${aiBaseUrl}/api/v1/:path*` });
    }
    return rules;
  },
  async redirects() {
    return [
      {
        source: "/businesses",
        destination: "/business",
        permanent: true,
      },
      {
        source: "/:locale(en|ar)/businesses",
        destination: "/:locale/business",
        permanent: true,
      },
    ];
  },
  async headers() {
    const securityHeaders = [
      { key: "X-Content-Type-Options", value: "nosniff" },
      { key: "Referrer-Policy", value: "strict-origin-when-cross-origin" },
      { key: "Permissions-Policy", value: "camera=(), microphone=(), geolocation=()" },
    ];
    if (!isPreviewContainer && process.env.DISABLE_CSP !== "true") {
      securityHeaders.push({ key: "X-Frame-Options", value: "SAMEORIGIN" });
    }
    return [
      {
        source: "/(.*)",
        headers: securityHeaders,
      },
    ];
  },
};

module.exports = nextConfig;
