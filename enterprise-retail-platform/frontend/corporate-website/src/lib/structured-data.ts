import { Metadata } from "next";

export interface OrganizationSchema {
  "@context": "https://schema.org";
  "@type": "Organization";
  name: string;
  url: string;
  logo: string;
  sameAs: string[];
  contactPoint: {
    "@type": "ContactPoint";
    telephone: string;
    contactType: string;
    availableLanguage: string[];
  };
  address: {
    "@type": "PostalAddress";
    streetAddress: string;
    addressLocality: string;
    addressCountry: string;
  };
}

export interface ProductSchema {
  "@context": "https://schema.org";
  "@type": "Product" | "SoftwareApplication";
  name: string;
  description: string;
  url: string;
  image?: string;
  brand: {
    "@type": "Brand";
    name: string;
  };
  offers: {
    "@type": "Offer";
    availability: "https://schema.org/InStock";
    priceCurrency: "USD";
    price: string;
    priceSpecification?: {
      "@type": "UnitPriceSpecification";
      priceComponentType: "https://schema.org/Subscription";
      billingDuration: "P1Y";
    };
  };
  applicationCategory?: "BusinessApplication";
  operatingSystem?: "Cloud";
}

export interface BreadcrumbSchema {
  "@context": "https://schema.org";
  "@type": "BreadcrumbList";
  itemListElement: Array<{
    "@type": "ListItem";
    position: number;
    name: string;
    item: string;
  }>;
}

export interface FAQSchema {
  "@context": "https://schema.org";
  "@type": "FAQPage";
  mainEntity: Array<{
    "@type": "Question";
    name: string;
    acceptedAnswer: {
      "@type": "Answer";
      text: string;
    };
  }>;
}

export interface WebSiteSchema {
  "@context": "https://schema.org";
  "@type": "WebSite";
  name: string;
  url: string;
  potentialAction: {
    "@type": "SearchAction";
    target: {
      "@type": "EntryPoint";
      urlTemplate: string;
    };
    "query-input": "required name=search_term_string";
  };
}

export interface ArticleSchema {
  "@context": "https://schema.org";
  "@type": "Article";
  headline: string;
  description: string;
  image?: string[];
  datePublished: string;
  dateModified: string;
  author: {
    "@type": "Organization";
    name: string;
    url: string;
  };
  publisher: {
    "@type": "Organization";
    name: string;
    logo: {
      "@type": "ImageObject";
      url: string;
    };
  };
  mainEntityOfPage: {
    "@type": "WebPage";
    "@id": string;
  };
}

export function generateOrganizationSchema(): OrganizationSchema {
  return {
    "@context": "https://schema.org",
    "@type": "Organization",
    name: "Retail Corp",
    url: "https://gulfretail.ai",
    logo: "https://gulfretail.ai/images/logo.svg",
    sameAs: [
      "https://www.linkedin.com/company/retail-corp",
      "https://twitter.com/retailcorp",
      "https://www.youtube.com/@retailcorp",
    ],
    contactPoint: {
      "@type": "ContactPoint",
      telephone: "+971-4-420-0000",
      contactType: "customer service",
      availableLanguage: ["English", "Arabic"],
    },
    address: {
      "@type": "PostalAddress",
      streetAddress: "Office 1401, Building 3, Dubai Design District (d3)",
      addressLocality: "Dubai",
      addressCountry: "UAE",
    },
  };
}

export function generateProductSchema(
  name: string,
  description: string,
  url: string,
  price: string = "0"
): ProductSchema {
  return {
    "@context": "https://schema.org",
    "@type": "SoftwareApplication",
    name,
    description,
    url: `https://gulfretail.ai${url}`,
    brand: {
      "@type": "Brand",
      name: "Retail Corp",
    },
    offers: {
      "@type": "Offer",
      availability: "https://schema.org/InStock",
      priceCurrency: "USD",
      price,
      priceSpecification: {
        "@type": "UnitPriceSpecification",
        priceComponentType: "https://schema.org/Subscription",
        billingDuration: "P1Y",
      },
    },
    applicationCategory: "BusinessApplication",
    operatingSystem: "Cloud",
  };
}

export function generateBreadcrumbSchema(
  items: Array<{ name: string; url: string }>
): BreadcrumbSchema {
  return {
    "@context": "https://schema.org",
    "@type": "BreadcrumbList",
    itemListElement: items.map((item, index) => ({
      "@type": "ListItem",
      position: index + 1,
      name: item.name,
      item: `https://gulfretail.ai${item.url}`,
    })),
  };
}

export function generateFAQSchema(
  faqs: Array<{ question: string; answer: string }>
): FAQSchema {
  return {
    "@context": "https://schema.org",
    "@type": "FAQPage",
    mainEntity: faqs.map((faq) => ({
      "@type": "Question",
      name: faq.question,
      acceptedAnswer: {
        "@type": "Answer",
        text: faq.answer,
      },
    })),
  };
}

export function generateWebSiteSchema(): WebSiteSchema {
  return {
    "@context": "https://schema.org",
    "@type": "WebSite",
    name: "Retail Corp",
    url: "https://gulfretail.ai",
    potentialAction: {
      "@type": "SearchAction",
      target: {
        "@type": "EntryPoint",
        urlTemplate: "https://gulfretail.ai/search?q={search_term_string}",
      },
      "query-input": "required name=search_term_string",
    },
  };
}

export function generateArticleSchema(
  headline: string,
  description: string,
  url: string,
  datePublished: string,
  dateModified: string
): ArticleSchema {
  return {
    "@context": "https://schema.org",
    "@type": "Article",
    headline,
    description,
    datePublished,
    dateModified,
    author: {
      "@type": "Organization",
      name: "Retail Corp",
      url: "https://gulfretail.ai",
    },
    publisher: {
      "@type": "Organization",
      name: "Retail Corp",
      logo: {
        "@type": "ImageObject",
        url: "https://gulfretail.ai/images/logo.svg",
      },
    },
    mainEntityOfPage: {
      "@type": "WebPage",
      "@id": `https://gulfretail.ai${url}`,
    },
  };
}

export function generateServiceSchema(
  name: string,
  description: string,
  url: string,
  provider: string = "Retail Corp"
) {
  return {
    "@context": "https://schema.org",
    "@type": "Service",
    name,
    description,
    url: `https://gulfretail.ai${url}`,
    provider: {
      "@type": "Organization",
      name: provider,
    },
    serviceType: "Enterprise Retail Intelligence Platform",
    areaServed: "Worldwide",
    availableChannel: {
      "@type": "ServiceChannel",
      serviceUrl: `https://gulfretail.ai${url}`,
      availableLanguage: ["English", "Arabic"],
    },
  };
}