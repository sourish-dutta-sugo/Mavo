export type FeedbackKind = 'bug' | 'glitch' | 'idea';

export const OWNER_FEEDBACK_EMAIL = 'wd630466@gmail.com';
export const FORMSUBMIT_AJAX_ENDPOINT = `https://formsubmit.co/ajax/${OWNER_FEEDBACK_EMAIL}`;

const FEEDBACK_LABELS: Record<FeedbackKind, string> = {
  bug: 'Bug Report',
  glitch: 'Visual Glitch',
  idea: 'New Idea',
};

export interface FeedbackInput {
  kind: FeedbackKind;
  message: string;
  contact?: string;
}

export interface FormattedFeedbackEmail {
  category: FeedbackKind;
  categoryLabel: string;
  reporter: string;
  hasReporterContact: boolean;
  replyTo?: string;
  subject: string;
  headline: string;
  body: string;
  recipientEmail: string;
  endpoint: string;
  formSubmitPayload: Record<string, string>;
  mailtoHref: string;
  gmailComposeHref: string;
}

export interface FeedbackSubmitResult {
  ok: boolean;
  formatted: FormattedFeedbackEmail;
  error?: string;
}

export function extractEmailAddress(raw: string): string | undefined {
  const trimmed = raw.trim();
  if (!trimmed) return undefined;
  const match = trimmed.match(/[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}/i);
  return match ? match[0].toLowerCase() : undefined;
}

export function formatFeedbackEmail(input: FeedbackInput): FormattedFeedbackEmail {
  const categoryLabel = FEEDBACK_LABELS[input.kind];
  const cleanedMessage = input.message.trim();
  const cleanedContact = (input.contact ?? '').trim();
  const hasReporterContact = cleanedContact.length > 0;
  const reporter = hasReporterContact ? cleanedContact : 'Anonymous user';
  const replyTo = extractEmailAddress(cleanedContact);

  const headline = `${categoryLabel} by ${reporter}`;
  const subject = `[Mavo] ${headline}`;

  const bodyLines = [
    headline,
    '----------------------------------------',
    `Category: ${categoryLabel}`,
    `User / Contact: ${hasReporterContact ? cleanedContact : 'Not mentioned'}`,
    '',
    'Details:',
    cleanedMessage,
  ];
  const body = bodyLines.join('\n');

  const formSubmitPayload: Record<string, string> = {
    _subject: subject,
    _template: 'table',
    _captcha: 'false',
    Category: categoryLabel,
    'Submitted by': reporter,
    Report: headline,
    Message: cleanedMessage,
  };

  if (replyTo) {
    formSubmitPayload._replyto = replyTo;
  }

  const mailtoHref = `mailto:${OWNER_FEEDBACK_EMAIL}?subject=${encodeURIComponent(
    subject
  )}&body=${encodeURIComponent(body)}`;

  const gmailComposeHref = `https://mail.google.com/mail/?view=cm&fs=1&to=${encodeURIComponent(
    OWNER_FEEDBACK_EMAIL
  )}&su=${encodeURIComponent(subject)}&body=${encodeURIComponent(body)}`;

  return {
    category: input.kind,
    categoryLabel,
    reporter,
    hasReporterContact,
    replyTo,
    subject,
    headline,
    body,
    recipientEmail: OWNER_FEEDBACK_EMAIL,
    endpoint: FORMSUBMIT_AJAX_ENDPOINT,
    formSubmitPayload,
    mailtoHref,
    gmailComposeHref,
  };
}

export async function submitFeedbackToOwnerGmail(
  input: FeedbackInput,
  fetchImpl: typeof fetch = fetch
): Promise<FeedbackSubmitResult> {
  const formatted = formatFeedbackEmail(input);

  if (!input.message.trim()) {
    return {
      ok: false,
      formatted,
      error: 'Please describe your bug report, visual glitch, or idea before submitting.',
    };
  }

  try {
    const response = await fetchImpl(formatted.endpoint, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'application/json',
      },
      body: JSON.stringify(formatted.formSubmitPayload),
    });

    const data = (await response.json().catch(() => null)) as {
      success?: boolean | string;
      message?: string;
    } | null;

    const accepted =
      response.ok &&
      (data === null || data.success === true || data.success === 'true');

    if (!accepted) {
      return {
        ok: false,
        formatted,
        error:
          data?.message ||
          'Direct email delivery could not complete right now. Use Send in Gmail below to dispatch it directly.',
      };
    }

    return {
      ok: true,
      formatted,
    };
  } catch {
    return {
      ok: false,
      formatted,
      error:
        'Network connection could not reach the Gmail relay. Use Send in Gmail below to dispatch this report directly.',
    };
  }
}
