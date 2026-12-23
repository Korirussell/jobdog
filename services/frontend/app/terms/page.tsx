import type { Metadata } from 'next';
import LegalPage, { CONTACT_PLACEHOLDER } from '@/components/LegalPage';

export const metadata: Metadata = { title: 'Terms | JobDog', robots: { index: false } };

export default function TermsPage() {
  return (
    <LegalPage title="Terms">
      <h2>What JobDog is</h2>
      <p>JobDog collects early-career job listings from employer job boards and public community lists, and gives AI feedback on resumes. It is free.</p>

      <h2>Job listings</h2>
      <p>We are not the employer and do not submit applications for you. Listings can be wrong, out of date or closed. Check the details on the employer&apos;s own page before you apply.</p>

      <h2>Resume feedback</h2>
      <p>Scores and suggestions are written by AI. They can be wrong and do not predict whether you will get an interview. Check every suggested edit, and keep your resume truthful.</p>

      <h2>Your account</h2>
      <ul>
        <li>Use an email address that belongs to you, and keep your password private.</li>
        <li>Upload only a resume you have the right to share.</li>
        <li>Do not try to break, overload or scrape the service, or report links falsely.</li>
      </ul>
      <p>We may limit or close accounts that do these things. You can delete your account at any time in Settings.</p>

      <h2>Your content</h2>
      <p>Your resume stays yours. You allow us to store and process it only to provide the service.</p>

      <h2>Availability</h2>
      <p>JobDog is provided as it is, without a promise that it will always be available or free of errors.</p>

      <h2>Contact</h2>
      <p>{CONTACT_PLACEHOLDER}</p>
    </LegalPage>
  );
}
