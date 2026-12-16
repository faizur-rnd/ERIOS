import Image from "next/image";
import Link from "next/link";
import { ArrowRight } from "lucide-react";

interface Props {
  imageUrl: string;
  title: string;
  description: string;
  capability?: string;
  href: string;
  priority?: boolean;
}

export function SolutionCard({
  imageUrl,
  title,
  description,
  capability,
  href,
  priority = false,
}: Props) {
  return (
    <Link
      href={href}
      className="group flex h-full flex-col overflow-hidden rounded-lg border border-[var(--corp-border,#e5e3df)] bg-[var(--corp-surface,#ffffff)] transition-shadow hover:shadow-lg focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--corp-accent,#b77d5b)] focus-visible:ring-offset-2"
    >
      <div className="relative aspect-[16/10] overflow-hidden bg-[var(--corp-sage,#e9eef1)]">
        <Image
          src={imageUrl}
          alt=""
          fill
          priority={priority}
          sizes="(min-width: 1024px) 33vw, (min-width: 768px) 50vw, 100vw"
          className="object-cover transition-transform duration-500 group-hover:scale-105"
        />
      </div>
      <div className="flex flex-1 flex-col p-6">
        {capability ? (
          <span className="mb-3 inline-flex w-fit rounded-full bg-corp-accent-15 px-3 py-1 text-sm font-medium text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]">
            {capability}
          </span>
        ) : null}
        <h3 className="text-xl font-semibold text-[var(--corp-heading,#263442)]">
          {title}
        </h3>
        <p className="mt-2 flex-1 text-[var(--corp-body,#59636d)]">{description}</p>
        <span className="mt-6 inline-flex items-center gap-2 text-sm font-medium text-[var(--corp-primary,#34495e)] dark:text-[var(--corp-accent-light,#e9dad0)]">
          Learn More
          <ArrowRight
            className="h-4 w-4 transition-transform group-hover:translate-x-1 rtl:rotate-180 rtl:group-hover:-translate-x-1"
            aria-hidden="true"
          />
        </span>
      </div>
    </Link>
  );
}
