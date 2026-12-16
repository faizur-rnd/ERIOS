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
    domains: ["localhost", "avatars.githubusercontent.com", "lh3.googleusercontent.com"],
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
};

module.exports = nextConfig;
