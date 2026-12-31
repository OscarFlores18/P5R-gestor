import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  output: "export",
  images: { unoptimized: true },
  devIndicators: false,   // sin el botón "N" de Next.js; los errores se siguen mostrando
};

export default nextConfig;
