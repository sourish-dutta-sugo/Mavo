import test from 'node:test';
import assert from 'node:assert/strict';
import {
  FORMSUBMIT_AJAX_ENDPOINT,
  OWNER_FEEDBACK_EMAIL,
  extractEmailAddress,
  formatFeedbackEmail,
  submitFeedbackToOwnerGmail,
} from './feedback';

test('formatFeedbackEmail formats Bug Report, Visual Glitch, and New Idea for footer Gmail', () => {
  const bugWithUser = formatFeedbackEmail({
    kind: 'bug',
    message: 'Save button did not respond on offline mode.',
    contact: 'rahul@kiranastore.in',
  });

  assert.equal(bugWithUser.recipientEmail, OWNER_FEEDBACK_EMAIL);
  assert.equal(bugWithUser.endpoint, FORMSUBMIT_AJAX_ENDPOINT);
  assert.equal(bugWithUser.headline, 'Bug Report by rahul@kiranastore.in');
  assert.equal(bugWithUser.subject, '[Mavo] Bug Report by rahul@kiranastore.in');
  assert.equal(bugWithUser.replyTo, 'rahul@kiranastore.in');
  assert.equal(bugWithUser.formSubmitPayload._replyto, 'rahul@kiranastore.in');
  assert.match(bugWithUser.body, /Bug Report by rahul@kiranastore\.in/);
  assert.match(bugWithUser.body, /Save button did not respond/);
  assert.match(bugWithUser.gmailComposeHref, /to=wd630466%40gmail\.com/);
  assert.match(bugWithUser.mailtoHref, /^mailto:wd630466@gmail\.com\?/);

  const glitchAnon = formatFeedbackEmail({
    kind: 'glitch',
    message: 'Navbar pill clipped slightly on split screen.',
    contact: '   ',
  });
  assert.equal(glitchAnon.headline, 'Visual Glitch by Anonymous user');
  assert.equal(glitchAnon.subject, '[Mavo] Visual Glitch by Anonymous user');
  assert.equal(glitchAnon.replyTo, undefined);
  assert.equal(glitchAnon.formSubmitPayload._replyto, undefined);

  const ideaUser = formatFeedbackEmail({
    kind: 'idea',
    message: 'Add barcode scanner option in Quick Sale.',
    contact: 'Suresh Traders (+91 98765 43210)',
  });
  assert.equal(ideaUser.headline, 'New Idea by Suresh Traders (+91 98765 43210)');
  assert.equal(ideaUser.formSubmitPayload.Category, 'New Idea');
  assert.ok(!ideaUser.body.includes('—'));
});

test('extractEmailAddress extracts lowercase email when mixed with username text', () => {
  assert.equal(extractEmailAddress('Ramesh <Ramesh.Shop@Gmail.com>'), 'ramesh.shop@gmail.com');
  assert.equal(extractEmailAddress('+91 98765 43210'), undefined);
});

test('submitFeedbackToOwnerGmail posts structured JSON to FormSubmit and handles failures cleanly', async () => {
  let capturedUrl = '';
  let capturedMethod = '';
  let capturedBody = '';

  const mockOkFetch = (async (input: RequestInfo | URL, init?: RequestInit) => {
    capturedUrl = String(input);
    capturedMethod = init?.method ?? 'GET';
    capturedBody = String(init?.body ?? '');
    return new Response(JSON.stringify({ success: 'true', message: 'Sent' }), {
      status: 200,
      headers: { 'Content-Type': 'application/json' },
    });
  }) as typeof fetch;

  const okRes = await submitFeedbackToOwnerGmail(
    {
      kind: 'bug',
      message: 'Invoice total took two taps.',
      contact: 'amit@shop.in',
    },
    mockOkFetch
  );

  assert.equal(okRes.ok, true);
  assert.equal(capturedUrl, FORMSUBMIT_AJAX_ENDPOINT);
  assert.equal(capturedMethod, 'POST');
  const parsed = JSON.parse(capturedBody) as Record<string, string>;
  assert.equal(parsed._subject, '[Mavo] Bug Report by amit@shop.in');
  assert.equal(parsed._replyto, 'amit@shop.in');

  const mockFailFetch = (async () => {
    return new Response(JSON.stringify({ success: 'false', message: 'Needs activation' }), {
      status: 400,
    });
  }) as typeof fetch;

  const failRes = await submitFeedbackToOwnerGmail(
    { kind: 'idea', message: 'Add thermal 2-inch receipt.' },
    mockFailFetch
  );
  assert.equal(failRes.ok, false);
  assert.match(failRes.error ?? '', /Needs activation/);
  assert.match(failRes.formatted.gmailComposeHref, /wd630466%40gmail\.com/);
});
