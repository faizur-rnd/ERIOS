export interface ContentSection {
  id: string; // e.g. "home-hero", "about-mission"
  pageId: string; // e.g. "home", "about"
  kind: "hero" | "text" | "cards" | "cta" | "features" | "stats";
  title?: string;
  body?: string; // rich text / markdown
  ctaLabel?: string;
  ctaHref?: string;
  items?: ContentItem[];
  locale: string; // "en"
  version: number; // increments on publish
  updatedAt: string; // ISO 8601
  isPublished: boolean;
  displayOrder: number;
  config?: Record<string, unknown>; // design overrides
}

export interface ContentItem {
  id: string;
  title: string;
  description?: string;
  imageUrl?: string;
  link?: string;
  category?: string;
  date?: string;
}

export interface ContentPage {
  id: string;
  slug: string;
  title: string;
  description?: string;
  sections: ContentSection[];
  version: number;
  updatedAt: string;
}
