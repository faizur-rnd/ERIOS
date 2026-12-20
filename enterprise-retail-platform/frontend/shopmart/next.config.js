const path = require("path");

/** @type {import('next').NextConfig} */
const backendOrigin = (
  process.env.INTERNAL_API_URL ||
  process.env.NEXT_PUBLIC_API_URL ||
  "http://localhost:8080"
).replace(/\/api\/?$/, "");

const nextConfig = {
  output: "standalone",
  outputFileTracingRoot: path.join(__dirname),
  reactStrictMode: true,
  images: {
    remotePatterns: [
      { protocol: "http", hostname: "localhost" },
      { protocol: "https", hostname: "avatars.githubusercontent.com" },
      { protocol: "https", hostname: "lh3.googleusercontent.com" },
    ],
  },
  async rewrites() {
    return [
      {
        source: "/api/backend/:path*",
        destination: `${backendOrigin}/api/:path*`,
      },
      {
        source: "/api/public/:path*",
        destination: `${backendOrigin}/api/public/:path*`,
      },
      {
        source: "/api/catalog/:path*",
        destination: `${backendOrigin}/api/catalog/:path*`,
      },
      {
        source: "/api/sales/:path*",
        destination: `${backendOrigin}/api/sales/:path*`,
      },
      {
        source: "/api/stores/:path*",
        destination: `${backendOrigin}/api/stores/:path*`,
      },
      {
        source: "/api/auth/:path*",
        destination: `${backendOrigin}/api/auth/:path*`,
      },
    ];
  },
  async headers() {
    return [
      {
        source: "/(.*)",
        headers: [
          { key: "X-Content-Type-Options", value: "nosniff" },
          { key: "X-Frame-Options", value: "SAMEORIGIN" },
          { key: "Referrer-Policy", value: "strict-origin-when-cross-origin" },
          { key: "Permissions-Policy", value: "camera=(), microphone=(), geolocation=()" },
        ],
      },
    ];
  },
};

module.exports = nextConfig;
