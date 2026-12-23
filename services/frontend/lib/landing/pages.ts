import { DEFAULT_FILTERS, graduationYears, type JobFilters } from '@/lib/jobs/filters';

export const FEWEST_JOBS = 5;

export interface LandingPage {
  slug: string;
  title: string;
  heading: string;
  includes: string;
  filters: JobFilters;
}

const NEW_SUMMER_FROM_MONTH = 5;

export function landingPages(now = new Date()): LandingPage[] {
  const nextSummer = now.getFullYear() + (now.getMonth() >= NEW_SUMMER_FROM_MONTH ? 1 : 0);
  const internships = [nextSummer, nextSummer + 1].map((year): LandingPage => ({
    slug: `summer-${year}-software-internships`,
    title: `Summer ${year} Software Internships`,
    heading: `Summer ${year} software internships`,
    includes: `Software internships with “Summer ${year}” in the title, in the US or remote.`,
    filters: { ...DEFAULT_FILTERS, search: `Summer ${year}` },
  }));
  const newGrad = graduationYears(now).map((year): LandingPage => ({
    slug: `class-of-${year}-new-grad-software-jobs`,
    title: `Class of ${year} New Grad Software Jobs`,
    heading: `New grad software jobs for the class of ${year}`,
    includes: `Software jobs whose posting accepts people graduating in ${year}, in the US or remote.`,
    filters: { ...DEFAULT_FILTERS, tab: 'newgrad', gradYear: year },
  }));
  const remote: LandingPage = {
    slug: 'remote-software-internships',
    title: 'Remote Software Internships',
    heading: 'Remote software internships',
    includes: 'Software internships that list a US or worldwide remote location.',
    filters: { ...DEFAULT_FILTERS, remote: true },
  };
  return [...internships, ...newGrad, remote];
}
