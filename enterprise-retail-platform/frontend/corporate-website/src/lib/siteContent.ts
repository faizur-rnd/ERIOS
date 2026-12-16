import type { ContentSection } from "@/types/content";

export const SITE = {
  name: "Retail Corp",
  legalName: "Retail Corp",
  tagline: "Building a Stronger Tomorrow",
  description:
    "Retail Corp is a corporate organisation focused on purposeful leadership, operational excellence, and long-term value.",
  url: process.env.NEXT_PUBLIC_SITE_URL || "https://gulfretail.ai",
} as const;

export const NAV_LINKS = [
  { label: "Company", href: "/en/company" },
  { label: "Businesses", href: "/en/business" },
  { label: "Brands", href: "/en/brands" },
  { label: "Solutions", href: "/solutions" },
  { label: "News", href: "/en/news" },
  { label: "Careers", href: "/en/careers" },
] as const;

const CONTENT_VERSION = 1;
const CONTENT_UPDATED_AT = "2026-01-01T00:00:00.000Z";

function section(
  id: string,
  pageId: string,
  kind: ContentSection["kind"],
  data: Partial<
    Omit<
      ContentSection,
      | "id"
      | "pageId"
      | "kind"
      | "locale"
      | "version"
      | "updatedAt"
      | "isPublished"
      | "displayOrder"
    >
  > = {},
  displayOrder = 1,
): ContentSection {
  return {
    id,
    pageId,
    kind,
    locale: "en",
    version: CONTENT_VERSION,
    updatedAt: CONTENT_UPDATED_AT,
    isPublished: true,
    displayOrder,
    ...data,
  };
}

export function getSection(
  sections: ContentSection[],
  id: string,
): ContentSection {
  const found = sections.find((item) => item.id === id);
  if (!found) {
    throw new Error(`Content section not found: ${id}`);
  }
  return found;
}

// CMS_PLACEHOLDER: replace with contentApi.getPage("home") when CMS is live.
export const HOME_SECTIONS: ContentSection[] = [
  section(
    "home-hero",
    "home",
    "hero",
    {
      title: "Building a Stronger Tomorrow",
      body: "Innovation. Excellence. Global Impact.",
      ctaLabel: "Discover More",
      ctaHref: "/about",
    },
    1,
  ),
  section(
    "home-intro",
    "home",
    "text",
    {
      title: "A Vision for Progress",
      body: "Purposeful leadership and operational excellence guide how we work. We believe progress is built through clear priorities, disciplined delivery, and a genuine commitment to the people we serve.\n\nWe take a long-term view. By combining practical expertise with a culture of continuous improvement, we create value that lasts for our clients, our people, and the communities in which we operate.",
      ctaLabel: "Discover Our Company",
      ctaHref: "/about",
    },
    2,
  ),
  section(
    "home-who-we-are",
    "home",
    "features",
    {
      title: "Who We Are",
      body: "We are a corporate organisation focused on progress, excellence, and responsible growth. Our work is guided by a clear sense of purpose and a commitment to doing things well.",
    },
    3,
  ),
  section(
    "home-solutions",
    "home",
    "cards",
    {
      title: "Our Solutions",
      body: "Discover the capabilities and solutions that support our vision and help organisations move forward with confidence.",
      ctaLabel: "View All Solutions",
      ctaHref: "/solutions",
    },
    4,
  ),
  section(
    "home-principles",
    "home",
    "features",
    {
      title: "The Principles That Drive Us",
      body: "Our principles shape the way we make decisions, work with partners, and deliver on our commitments.",
    },
    5,
  ),
  section(
    "home-capabilities",
    "home",
    "features",
    {
      title: "Built on Strong Foundations",
      body: "Our strength comes from the people, processes, expertise, and partnerships that support everything we do.",
    },
    6,
  ),
  section(
    "home-insights",
    "home",
    "cards",
    {
      title: "Latest Insights",
      body: "Ideas, updates, and perspectives that reflect our commitment to progress and excellence.",
      ctaLabel: "View All Insights",
      ctaHref: "/insights",
    },
    7,
  ),
  section(
    "home-careers-cta",
    "home",
    "cta",
    {
      title: "Build Your Future With Us",
      body: "Join a team that values ideas, encourages growth, and works together to create meaningful progress.",
      ctaLabel: "Explore Careers",
      ctaHref: "/careers",
    },
    8,
  ),
  section(
    "home-contact-cta",
    "home",
    "cta",
    {
      title: "Let's Build Something Stronger Together",
      body: "Connect with our team to learn more about our organisation, capabilities, and opportunities.",
      ctaLabel: "Contact Us",
      ctaHref: "/contact",
    },
    9,
  ),
];

// CMS_PLACEHOLDER: replace with contentApi.getPage("about") when CMS is live.
export const ABOUT_SECTIONS: ContentSection[] = [
  section(
    "about-hero",
    "about",
    "hero",
    {
      title: "About Our Company",
      body: "Our Story. Our Purpose. Our Commitment to Excellence.",
    },
    1,
  ),
  section(
    "about-intro",
    "about",
    "text",
    {
      title: "Who We Are",
      body: "We are a purpose-driven organisation working to build a sustainable future. Excellence, innovation, and responsible growth sit at the centre of our approach, supported by capable people and a long-term vision.\n\nOur work brings together diverse expertise and a shared commitment to quality. We listen carefully, plan deliberately, and deliver with consistency.",
    },
    2,
  ),
  section(
    "about-story",
    "about",
    "text",
    {
      title: "Our Journey",
      body: "Our journey is defined by a commitment to progress. Each stage of our development has been shaped by continuous improvement, a willingness to learn, and the pursuit of excellence.\n\nVerified company history, founding information, and milestone details will be published here once they have been approved for release.",
    },
    3,
  ),
  section(
    "about-vision",
    "about",
    "text",
    {
      title: "Our Vision",
      body: "To build a respected and forward-looking organisation recognised for excellence, innovation, and lasting value.",
    },
    4,
  ),
  section(
    "about-mission",
    "about",
    "text",
    {
      title: "Our Mission",
      body: "To deliver meaningful value through quality, integrity, customer commitment, and continuous improvement.",
    },
    5,
  ),
  section(
    "about-values",
    "about",
    "features",
    {
      title: "What We Stand For",
      body: "Our values are the foundation of how we work together and how we serve our clients.",
    },
    6,
  ),
  section(
    "about-approach",
    "about",
    "features",
    {
      title: "How We Create Value",
      body: "A clear, repeatable approach helps us turn intent into outcomes.",
    },
    7,
  ),
  section(
    "about-cta",
    "about",
    "cta",
    {
      title: "Discover What Drives Us",
      body: "Explore the capabilities that support our commitment to progress and excellence.",
      ctaLabel: "Explore Our Solutions",
      ctaHref: "/solutions",
    },
    8,
  ),
];

// CMS_PLACEHOLDER: replace with contentApi.getPage("solutions") when CMS is live.
export const SOLUTIONS_SECTIONS: ContentSection[] = [
  section(
    "solutions-hero",
    "solutions",
    "hero",
    {
      title: "Solutions That Create Progress",
      body: "Discover the expertise, capabilities, and services that support our commitment to excellence.",
    },
    1,
  ),
  section(
    "solutions-intro",
    "solutions",
    "text",
    {
      title: "Our Solutions and Capabilities",
      body: "We combine quality, practical expertise, and a clear understanding of client needs. Our solutions are designed to be relevant, workable, and aligned with the outcomes that matter most.\n\nEvery engagement begins with listening. From there, we shape an approach that reflects the operating context and supports sustainable improvement.",
    },
    2,
  ),
  section(
    "solutions-directory",
    "solutions",
    "cards",
    {
      title: "Our Solutions",
      body: "Explore the areas in which we support organisations.",
    },
    3,
  ),
  section(
    "solutions-approach",
    "solutions",
    "features",
    {
      title: "A Commitment to Excellence",
      body: "The standards that guide how we work and how we deliver.",
    },
    4,
  ),
  section(
    "solutions-cta",
    "solutions",
    "cta",
    {
      title: "Let's Discuss Your Requirements",
      body: "Speak with our team about your priorities, challenges, and the outcomes you are working towards.",
      ctaLabel: "Contact Our Team",
      ctaHref: "/contact",
    },
    5,
  ),
];

export interface ValueItem {
  title: string;
  description: string;
  icon: string;
}

export const ABOUT_VALUES: ValueItem[] = [
  {
    title: "Integrity",
    description:
      "We act honestly and consistently, and we keep our commitments.",
    icon: "shield",
  },
  {
    title: "Excellence",
    description:
      "We set high standards and take pride in doing things well.",
    icon: "award",
  },
  {
    title: "Innovation",
    description:
      "We look for better ways to solve problems and improve outcomes.",
    icon: "lightbulb",
  },
  {
    title: "Accountability",
    description:
      "We take ownership of our work and are transparent about progress.",
    icon: "check",
  },
  {
    title: "Collaboration",
    description:
      "We work openly across teams and with our partners to achieve more.",
    icon: "handshake",
  },
  {
    title: "Responsibility",
    description:
      "We consider the long-term impact of our decisions on people and planet.",
    icon: "leaf",
  },
];

export const PRINCIPLES: ValueItem[] = [
  {
    title: "Excellence",
    description: "A disciplined focus on quality in everything we deliver.",
    icon: "award",
  },
  {
    title: "Innovation",
    description: "A practical curiosity that turns ideas into better outcomes.",
    icon: "lightbulb",
  },
  {
    title: "Integrity",
    description: "Honest, consistent behaviour and respect for our commitments.",
    icon: "shield",
  },
  {
    title: "Commitment",
    description: "Dedication to the work, the team, and the people we serve.",
    icon: "handshake",
  },
  {
    title: "Responsible Growth",
    description: "Progress that is balanced, considered, and built to last.",
    icon: "leaf",
  },
  {
    title: "Customer Focus",
    description: "Listening carefully and responding to what matters most.",
    icon: "users",
  },
];

export const CAPABILITIES: ValueItem[] = [
  {
    title: "People and expertise",
    description:
      "Experienced teams with the knowledge and judgement to deliver with confidence.",
    icon: "users",
  },
  {
    title: "Operational capabilities",
    description:
      "Clear processes and disciplined execution that keep work moving.",
    icon: "settings",
  },
  {
    title: "Quality and standards",
    description:
      "Consistent standards and review practices that support reliable outcomes.",
    icon: "award",
  },
  {
    title: "Technology and innovation",
    description:
      "Thoughtful use of technology to improve how work is done.",
    icon: "cpu",
  },
];

export const APPROACH_STEPS = [
  {
    title: "Understand",
    description:
      "We start by listening, clarifying priorities, and building a shared understanding of the context.",
  },
  {
    title: "Innovate",
    description:
      "We explore practical options and shape an approach that fits the need.",
  },
  {
    title: "Deliver",
    description:
      "We execute with discipline, communicate clearly, and stay focused on outcomes.",
  },
  {
    title: "Improve",
    description:
      "We review what we have learned and refine the approach for lasting value.",
  },
];

export const SOLUTION_APPROACH: ValueItem[] = [
  {
    title: "Quality",
    description: "A consistent standard applied from first conversation to delivery.",
    icon: "award",
  },
  {
    title: "Expertise",
    description: "Practical knowledge shaped by real operating experience.",
    icon: "users",
  },
  {
    title: "Innovation",
    description: "Considered improvement rather than change for its own sake.",
    icon: "lightbulb",
  },
  {
    title: "Reliability",
    description: "Clear communication and dependable delivery.",
    icon: "shield",
  },
];

export const WORKPLACE_VALUES: ValueItem[] = [
  {
    title: "Collaboration",
    description: "We achieve more when we work together openly.",
    icon: "handshake",
  },
  {
    title: "Learning",
    description: "We invest in growth, curiosity, and continuous development.",
    icon: "lightbulb",
  },
  {
    title: "Respect",
    description: "We treat people with consideration and fairness.",
    icon: "users",
  },
  {
    title: "Accountability",
    description: "We take ownership and follow through on our commitments.",
    icon: "check",
  },
  {
    title: "Innovation",
    description: "We encourage new ideas and thoughtful improvement.",
    icon: "cpu",
  },
];

export interface SolutionContent {
  slug: string;
  title: string;
  shortDescription: string;
  capability: string;
  imageUrl: string;
  overview: string;
  capabilities: string[];
  approach: { title: string; description: string }[];
  benefits: { title: string; description: string }[];
}

export const SOLUTIONS: SolutionContent[] = [
  {
    slug: "inventory-optimization",
    title: "Inventory Optimization",
    shortDescription:
      "Support demand forecasting, replenishment, and allocation with shared operational data.",
    capability: "Demand and supply planning",
    imageUrl:
      "https://images.unsplash.com/photo-1553413077-190dd305871c?auto=format&fit=crop&w=1600&q=80",
    overview:
      "Inventory Optimization brings planning, replenishment, and allocation into a single view so teams can make consistent decisions with the information they already hold. The focus is on practical improvements in availability, working capital, and operational clarity.",
    capabilities: [
      "Demand and replenishment planning",
      "Allocation and distribution visibility",
      "Inventory performance reporting",
      "Exception-based review workflows",
    ],
    approach: [
      {
        title: "Understand",
        description:
          "Review current planning inputs, constraints, and decision points.",
      },
      {
        title: "Design",
        description:
          "Define a practical operating model and reporting rhythm.",
      },
      {
        title: "Improve",
        description:
          "Track outcomes and refine the model over time.",
      },
    ],
    benefits: [
      {
        title: "Clearer decisions",
        description: "A shared view of inventory signals and priorities.",
      },
      {
        title: "Better coordination",
        description:
          "Planning and store teams work from the same information.",
      },
      {
        title: "Sustainable improvement",
        description:
          "Repeatable processes that support long-term performance.",
      },
    ],
  },
  {
    slug: "omnichannel-excellence",
    title: "Omnichannel Excellence",
    shortDescription:
      "Support connected online and in-store operations with inventory visibility and store workflow data.",
    capability: "Connected retail operations",
    imageUrl:
      "https://images.unsplash.com/photo-1441986300917-64674bd600d8?auto=format&fit=crop&w=1600&q=80",
    overview:
      "Omnichannel Excellence helps organisations connect the signals and workflows that sit behind online and in-store operations. The aim is a more consistent experience for customers and a clearer picture for the teams supporting them.",
    capabilities: [
      "Inventory visibility across channels",
      "Fulfilment and store workflow alignment",
      "Customer journey reporting",
      "Operational exception management",
    ],
    approach: [
      {
        title: "Map",
        description:
          "Understand the current channel structure and hand-off points.",
      },
      {
        title: "Align",
        description:
          "Agree shared priorities, measures, and operating rhythms.",
      },
      {
        title: "Sustain",
        description:
          "Embed review practices that keep channels working together.",
      },
    ],
    benefits: [
      {
        title: "A joined-up view",
        description:
          "Clearer visibility across the customer journey and operations.",
      },
      {
        title: "Consistent service",
        description:
          "Shared information supports more predictable experiences.",
      },
      {
        title: "Faster response",
        description:
          "Teams can identify and act on exceptions with confidence.",
      },
    ],
  },
  {
    slug: "margin-expansion",
    title: "Margin Expansion",
    shortDescription:
      "Support procurement, pricing, and cost control with disciplined processes and better information.",
    capability: "Procurement and cost control",
    imageUrl:
      "https://images.unsplash.com/photo-1460925895917-afdab827c52f?auto=format&fit=crop&w=1600&q=80",
    overview:
      "Margin Expansion focuses on the commercial disciplines that protect and improve value. By bringing procurement, pricing, and cost information together, teams can make more informed decisions and manage trade-offs with greater clarity.",
    capabilities: [
      "Procurement and supplier review",
      "Pricing and promotion analysis",
      "Cost visibility and variance reporting",
      "Commercial performance reviews",
    ],
    approach: [
      {
        title: "Baseline",
        description:
          "Establish a clear view of current commercial performance.",
      },
      {
        title: "Prioritise",
        description:
          "Identify the areas with the greatest opportunity and feasibility.",
      },
      {
        title: "Embed",
        description:
          "Build review routines that protect improvements over time.",
      },
    ],
    benefits: [
      {
        title: "Informed negotiation",
        description:
          "Better information supports more confident commercial decisions.",
      },
      {
        title: "Clearer trade-offs",
        description:
          "Teams can see the impact of pricing and cost decisions.",
      },
      {
        title: "Disciplined improvement",
        description:
          "Regular reviews help sustain progress and accountability.",
      },
    ],
  },
  {
    slug: "store-productivity",
    title: "Store Productivity",
    shortDescription:
      "Support store teams with clearer tasks, consistent standards, and practical performance visibility.",
    capability: "Store operations",
    imageUrl:
      "https://images.unsplash.com/photo-1556742049-0cfed4f6a45d?auto=format&fit=crop&w=1600&q=80",
    overview:
      "Store Productivity is about giving store teams the clarity and support they need to do their best work. Clear task management, consistent standards, and practical reporting help reduce friction and free up time for customers.",
    capabilities: [
      "Task and checklist management",
      "Standards and compliance tracking",
      "Store performance reporting",
      "Team communication and hand-overs",
    ],
    approach: [
      {
        title: "Observe",
        description:
          "Understand the store routine and where time is lost.",
      },
      {
        title: "Simplify",
        description:
          "Remove unnecessary steps and clarify priorities.",
      },
      {
        title: "Support",
        description:
          "Provide the tools and feedback that help teams sustain change.",
      },
    ],
    benefits: [
      {
        title: "More time for customers",
        description:
          "Simpler routines reduce administrative burden in store.",
      },
      {
        title: "Consistent standards",
        description:
          "Clear expectations support reliable execution.",
      },
      {
        title: "Visible performance",
        description:
          "Practical reporting helps teams see what is working.",
      },
    ],
  },
  {
    slug: "new-store-launch",
    title: "New Store Launch",
    shortDescription:
      "Support launch readiness with structured planning, clear ownership, and practical coordination.",
    capability: "Launch readiness",
    imageUrl:
      "https://images.unsplash.com/photo-1497366216548-37526070297c?auto=format&fit=crop&w=1600&q=80",
    overview:
      "New Store Launch helps teams prepare with confidence. Structured planning, clear ownership, and practical coordination reduce avoidable risk and help new locations open in a consistent, well-supported way.",
    capabilities: [
      "Launch planning and milestones",
      "Assortment and inventory readiness",
      "Team training and communication",
      "Opening performance review",
    ],
    approach: [
      {
        title: "Plan",
        description:
          "Define the critical path, owners, and decision points.",
      },
      {
        title: "Prepare",
        description:
          "Coordinate people, stock, systems, and standards.",
      },
      {
        title: "Review",
        description:
          "Capture lessons and apply them to future openings.",
      },
    ],
    benefits: [
      {
        title: "Clear accountability",
        description:
          "Every milestone has a named owner and a review point.",
      },
      {
        title: "Reduced risk",
        description:
          "Structured preparation helps surface issues early.",
      },
      {
        title: "Better openings",
        description:
          "Consistent practice improves the experience for teams and customers.",
      },
    ],
  },
  {
    slug: "sustainability-compliance",
    title: "Sustainability and Compliance",
    shortDescription:
      "Support responsible operations with clearer reporting, traceable processes, and audit-ready records.",
    capability: "Responsible operations",
    imageUrl:
      "https://images.unsplash.com/photo-1542601906990-b4d3fb778b09?auto=format&fit=crop&w=1600&q=80",
    overview:
      "Sustainability and Compliance helps organisations strengthen the processes behind responsible operations. Clearer reporting, traceable workflows, and well-organised records make it easier to demonstrate progress and respond to scrutiny.",
    capabilities: [
      "Sustainability reporting support",
      "Process traceability and controls",
      "Audit-ready documentation",
      "Continuous improvement reviews",
    ],
    approach: [
      {
        title: "Assess",
        description:
          "Understand current obligations, controls, and reporting needs.",
      },
      {
        title: "Strengthen",
        description:
          "Improve the processes and records that support assurance.",
      },
      {
        title: "Demonstrate",
        description:
          "Present clear, consistent information to stakeholders.",
      },
    ],
    benefits: [
      {
        title: "Greater confidence",
        description:
          "Well-organised evidence supports assurance activities.",
      },
      {
        title: "Clearer reporting",
        description:
          "Consistent information makes progress easier to explain.",
      },
      {
        title: "Responsible practice",
        description:
          "Embedded review routines support long-term improvement.",
      },
    ],
  },
];

export function getSolution(slug: string): SolutionContent | undefined {
  return SOLUTIONS.find((solution) => solution.slug === slug);
}

export interface InsightContent {
  slug: string;
  title: string;
  category: string;
  date: string;
  summary: string;
  imageUrl: string;
  content: { heading?: string; paragraphs: string[] }[];
}

// CMS_PLACEHOLDER: replace with contentApi.getPage("insights") when CMS is live.
export const INSIGHTS: InsightContent[] = [
  {
    slug: "building-resilient-operations",
    title: "Building Resilient Operations",
    category: "Perspective",
    date: "2026-01-15",
    summary:
      "A look at how organisations can strengthen operational resilience through clarity, discipline, and continuous improvement.",
    imageUrl:
      "https://images.unsplash.com/photo-1454165804606-c3d57bc86b40?auto=format&fit=crop&w=1600&q=80",
    content: [
      {
        heading: "Resilience starts with clarity",
        paragraphs: [
          "Resilient operations are rarely the result of a single initiative. They are built through a clear understanding of priorities, constraints, and the decisions that matter most.",
          "When teams share a common view of what good looks like, they are better placed to respond to change without losing sight of the outcome.",
        ],
      },
      {
        heading: "Discipline over heroics",
        paragraphs: [
          "There is a temptation to rely on extraordinary effort when pressure rises. A more sustainable approach is to strengthen the routines that make ordinary work reliable.",
          "Simple practices — clear ownership, regular review, and honest reporting — create a foundation that holds up when circumstances shift.",
        ],
      },
      {
        heading: "Improvement as a habit",
        paragraphs: [
          "Resilience improves when learning is treated as part of the work rather than an occasional exercise. Small, consistent adjustments often deliver more value than infrequent large-scale change.",
          "The organisations that adapt well tend to be those that review openly, act on what they learn, and keep improving the basics.",
        ],
      },
    ],
  },
  {
    slug: "the-value-of-connected-data",
    title: "The Value of Connected Data",
    category: "Technology",
    date: "2026-02-02",
    summary:
      "Why consistent, well-governed information is a foundation for better decisions.",
    imageUrl:
      "https://images.unsplash.com/photo-1551288049-bebda4e38f71?auto=format&fit=crop&w=1600&q=80",
    content: [
      {
        heading: "From information to understanding",
        paragraphs: [
          "Most organisations have more information than they can easily use. The challenge is not collection but connection — bringing related signals together in a way that supports a clear decision.",
          "Connected data reduces the effort required to reconcile different views and helps teams focus on the question in front of them.",
        ],
      },
      {
        heading: "Governance matters",
        paragraphs: [
          "Consistency depends on agreed definitions, clear ownership, and sensible controls. Without these, even well-designed reporting can create confusion.",
          "Good governance is not about restriction. It is about making information trustworthy enough to act on with confidence.",
        ],
      },
      {
        heading: "Start with the decision",
        paragraphs: [
          "The most useful data programmes begin with the decisions they need to support. Working backwards from that point keeps effort focused and makes progress easier to measure.",
          "A pragmatic starting point is often a single, well-defined question that matters to the business today.",
        ],
      },
    ],
  },
  {
    slug: "designing-for-long-term-growth",
    title: "Designing for Long-Term Growth",
    category: "Leadership",
    date: "2026-02-20",
    summary:
      "Practical principles for balancing ambition with responsible, sustainable growth.",
    imageUrl:
      "https://images.unsplash.com/photo-1521737604893-d14cc237f11d?auto=format&fit=crop&w=1600&q=80",
    content: [
      {
        heading: "Ambition with perspective",
        paragraphs: [
          "Growth creates opportunity, but it also places pressure on people, processes, and resources. The most durable progress comes from balancing ambition with a realistic view of what can be sustained.",
          "Taking a longer perspective helps leaders make trade-offs that protect the organisation's capacity to deliver over time.",
        ],
      },
      {
        heading: "Invest in the foundations",
        paragraphs: [
          "Capable people, clear processes, and dependable information are not glamorous investments, but they are what make growth possible.",
          "Organisations that strengthen these foundations early tend to find each subsequent step easier to take.",
        ],
      },
      {
        heading: "Measure what matters",
        paragraphs: [
          "A small number of well-chosen measures can be more useful than a large dashboard. The goal is to understand whether the organisation is moving in the right direction and where attention is needed.",
          "Regular, honest review keeps strategy connected to reality and makes it easier to adjust course when required.",
        ],
      },
    ],
  },
];

export function getInsight(slug: string): InsightContent | undefined {
  return INSIGHTS.find((insight) => insight.slug === slug);
}

export const HERO_SLIDES = [
  {
    heading: "Building a Stronger Tomorrow",
    supporting: "Innovation. Excellence. Global Impact.",
    ctaLabel: "Discover More",
    ctaHref: "/about",
    imageUrl:
      "https://images.unsplash.com/photo-1486406146926-c627a92ad1ab?auto=format&fit=crop&w=1920&q=80",
  },
  {
    heading: "Driven by Purpose. Built for Progress.",
    supporting: "Creating value through vision, people, and innovation.",
    ctaLabel: "Discover More",
    ctaHref: "/about",
    imageUrl:
      "https://images.unsplash.com/photo-1497366811353-6870744d04b2?auto=format&fit=crop&w=1920&q=80",
  },
  {
    heading: "Excellence in Every Endeavour",
    supporting: "Committed to quality, responsibility, and sustainable growth.",
    ctaLabel: "Discover More",
    ctaHref: "/about",
    imageUrl:
      "https://images.unsplash.com/photo-1504384308090-c894fdcc538d?auto=format&fit=crop&w=1920&q=80",
  },
  {
    heading: "A Vision Beyond Today",
    supporting: "Building lasting value for generations to come.",
    ctaLabel: "Discover More",
    ctaHref: "/about",
    imageUrl:
      "https://images.unsplash.com/photo-1522071820081-009f0129c71c?auto=format&fit=crop&w=1920&q=80",
  },
] as const;
