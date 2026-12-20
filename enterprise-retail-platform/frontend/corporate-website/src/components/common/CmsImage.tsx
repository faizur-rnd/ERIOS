"use client";

import Image, { type ImageProps } from "next/image";

const OPTIMIZABLE_HOSTS = new Set([
  "localhost",
  "avatars.githubusercontent.com",
  "lh3.googleusercontent.com",
  "images.unsplash.com",
]);

function shouldBypassOptimization(src: ImageProps["src"]): boolean {
  if (typeof src !== "string") return false;
  if (src.startsWith("/")) return false;
  try {
    const { hostname, protocol } = new URL(src);
    if (protocol !== "https:" && protocol !== "http:") return true;
    if (OPTIMIZABLE_HOSTS.has(hostname)) return false;
    if (hostname.endsWith(".s3.amazonaws.com") || hostname.endsWith(".cloudfront.net")) {
      return false;
    }
    return true;
  } catch {
    return true;
  }
}

export function CmsImage({ src, alt, unoptimized, ...rest }: ImageProps) {
  return (
    <Image
      src={src}
      alt={alt}
      unoptimized={unoptimized ?? shouldBypassOptimization(src)}
      {...rest}
    />
  );
}
