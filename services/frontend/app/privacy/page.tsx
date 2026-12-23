import type { Metadata } from 'next';
import LegalPage, { CONTACT_PLACEHOLDER } from '@/components/LegalPage';

export const metadata: Metadata = { title: 'Privacy | JobDog', robots: { index: false } };

export default function PrivacyPage() {
  return (
    <LegalPage title="Privacy">
      <p>JobDog is a job board and resume reviewer run by one developer. This page says what we keep, why, and how to remove it.</p>

      <h2>If you only browse</h2>
      <p>You do not need an account. We use Vercel Analytics to count page views. It does not use cookies. We also keep daily totals of visits and Apply clicks, with nothing that identifies you.</p>

      <h2>If you create an account</h2>
      <ul>
        <li>Your email, display name and, if you chose one, a scrambled (hashed) password.</li>
        <li>If you sign in with Google or GitHub, the ID and verified email they give us. We never see your password there.</li>
        <li>The jobs you save, the applications you track, your notes, and your answers about whether links work.</li>
        <li>Your email alerts, and which jobs we have already emailed you.</li>
        <li>When you were last active.</li>
        <li>If you ask for emails, our email provider, Resend, receives your address and the message.</li>
        <li>One cookie that keeps you signed in for up to 7 days.</li>
      </ul>

      <h2>If you upload a resume</h2>
      <ul>
        <li>We store the PDF privately with Cloudflare, and the feedback in our database on Amazon Web Services.</li>
        <li>We send the text to OpenAI to read your skills and write the review.</li>
        <li>Before sending it, we try to remove your name, email, phone number, street address and personal links. This is automatic and can miss something unusual.</li>
        <li>The review is an AI opinion. It is not shared with employers.</li>
      </ul>

      <h2>Sharing</h2>
      <p>Your score is private unless you turn on sharing. Your resume PDF needs a second, separate choice. Turn either off at any time in Settings.</p>

      <h2>Deleting your data</h2>
      <p>Deleting a resume removes the file and its reviews. Deleting your account in Settings removes your account, resumes, reviews, saved jobs, applications and reports. Copies may remain for a limited time in backups and with the providers above, under their own policies.</p>

      <h2>What we do not do</h2>
      <p>We do not sell your data or show advertising.</p>

      <h2>Contact</h2>
      <p>{CONTACT_PLACEHOLDER}</p>
    </LegalPage>
  );
}
