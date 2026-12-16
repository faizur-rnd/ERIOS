import Image from "next/image";
import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { formatDate } from "@/lib/utils";

interface Props {
  imageUrl: string;
  category: string;
  date: string;
  title: string;
  description: string;
  href: string;
  priority?: boolean;
}

export function InsightCard({
  imageUrl,
  category,
  date,
  title,
  description,
  href,
  priority = false,
}: Props) {
  return (
    <article className="group flex h-full flex-col overflow-hidden rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] transition-shadow hover:shadow-lg">
      <Link
        href={href}
        className="relative block aspect-[16/10] overflow-hidden bg-[var(--corp-sage,#e9eef1)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-inset"
        tabIndex={-1}
        aria-hidden="true"
      >
        <Image
          src={imageUrl}
          alt=""
          fill
          priority={priority}
          sizes="(min-width: 1024px) 33vw, (min-width: 768px) 50vw, 100vw"
          className="object-cover transition-transform duration-500 group-hover:scale-105"
        />
      </Link>
      <div className="flex flex-1 flex-col p-6">
        <div className="mb-3 flex flex-wrap items-center gap-3 text-sm">
          <span className="inline-block rounded-full bg-corp-accent-15 px-3 py-1 font-medium text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]">
            {category}
          </span>
          <time dateTime={date} className="text-[var(--corp-secondary,#77838e)]">
            {formatDate(date, "en-US", { timeZone: "UTC" })}
          </time>
        </div>
        <h3 className="text-lg font-semibold text-[var(--corp-heading,#263442)]">
          <Link
            href={href}
            className="transition-colors hover:text-[var(--corp-primary,#34495e)] focus-visible:outline-none focus-visible:underline dark:hover:text-[var(--corp-accent-light,#e9dad0)]"
          >
            {title}
          </Link>
        </h3>
        <p className="mt-2 flex-1 text-[var(--corp-body,#59636d)]">
          {description}
        </p>
        <Link
          href={href}
          className="mt-5 inline-flex items-center gap-2 text-sm font-medium text-[var(--corp-primary,#34495e)] focus-visible:outline-none focus-visible:underline dark:text-[var(--corp-accent-light,#e9dad0)]"
        >
          Read More
          <ArrowRight
            className="h-4 w-4 transition-transform group-hover:translate-x-1 rtl:rotate-180 rtl:group-hover:-translate-x-1"
            aria-hidden="true"
          />
        </Link>
      </div>
    </article>
  );
}
