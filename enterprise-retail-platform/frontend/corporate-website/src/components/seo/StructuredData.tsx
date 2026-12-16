const SITE_URL = process.env.NEXT_PUBLIC_SITE_URL || "https://gulfretail.ai";

export function generateOrganizationSchemaJson(): string {
  const schema = {
    "@context": "https://schema.org",
    "@type": "Organization",
    name: "Retail Corp",
    url: SITE_URL,
    logo: `${SITE_URL}/images/logo.svg`,
  };
  return JSON.stringify(schema);
}

export function generateWebsiteSchemaJson(): string {
  const schema = {
    "@context": "https://schema.org",
    "@type": "WebSite",
    name: "Retail Corp",
    url: SITE_URL,
    potentialAction: {
      "@type": "SearchAction",
      target: {
        "@type": "EntryPoint",
        urlTemplate: `${SITE_URL}/en/search?q={search_term_string}`,
      },
      "query-input": "required name=search_term_string",
    },
  };
  return JSON.stringify(schema);
}

export function generateArticleSchemaJson(
  headline: string,
  description: string,
  url: string,
  datePublished: string,
  dateModified: string
): string {
  const schema = {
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
  return JSON.stringify(schema);
}

export function generateServiceSchemaJson(
  name: string,
  description: string,
  url: string,
  provider: string = "Retail Corp"
): string {
  const schema = {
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
  return JSON.stringify(schema);
}

export function generateProductSchemaJson(
  name: string,
  description: string,
  url: string,
  price: string = "0"
): string {
  const schema = {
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
  return JSON.stringify(schema);
}

export function generateBreadcrumbSchemaJson(
  items: Array<{ name: string; url: string }>
): string {
  const schema = {
    "@context": "https://schema.org",
    "@type": "BreadcrumbList",
    itemListElement: items.map((item, index) => ({
      "@type": "ListItem",
      position: index + 1,
      name: item.name,
      item: `https://gulfretail.ai${item.url}`,
    })),
  };
  return JSON.stringify(schema);
}

export function generateFAQSchemaJson(
  faqs: Array<{ question: string; answer: string }>
): string {
  const schema = {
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
  return JSON.stringify(schema);
}