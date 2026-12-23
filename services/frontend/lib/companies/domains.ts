const DOMAINS: Record<string, string> = {
  'google': 'google.com', 'meta': 'meta.com', 'facebook': 'facebook.com', 'amazon': 'amazon.com', 'apple': 'apple.com',
  'microsoft': 'microsoft.com', 'netflix': 'netflix.com', 'stripe': 'stripe.com', 'airbnb': 'airbnb.com', 'uber': 'uber.com',
  'lyft': 'lyft.com', 'twitter': 'twitter.com', 'x': 'x.com', 'linkedin': 'linkedin.com', 'salesforce': 'salesforce.com',
  'adobe': 'adobe.com', 'nvidia': 'nvidia.com', 'intel': 'intel.com', 'amd': 'amd.com', 'shopify': 'shopify.com',
  'coinbase': 'coinbase.com', 'doordash': 'doordash.com', 'robinhood': 'robinhood.com', 'plaid': 'plaid.com',
  'databricks': 'databricks.com', 'figma': 'figma.com', 'notion': 'notion.so', 'discord': 'discord.com', 'duolingo': 'duolingo.com',
  'instacart': 'instacart.com', 'snowflake': 'snowflake.com', 'twilio': 'twilio.com', 'zendesk': 'zendesk.com', 'zoom': 'zoom.us',
  'cloudflare': 'cloudflare.com', 'okta': 'okta.com', 'mongodb': 'mongodb.com', 'palantir': 'palantir.com', 'reddit': 'reddit.com',
  'ramp': 'ramp.com', 'anduril': 'anduril.com', 'scale ai': 'scale.com', 'brex': 'brex.com', 'rippling': 'rippling.com',
  'gusto': 'gusto.com', 'retool': 'retool.com', 'airtable': 'airtable.com', 'confluent': 'confluent.io', 'samsara': 'samsara.com',
  'pagerduty': 'pagerduty.com', 'hashicorp': 'hashicorp.com', 'mixpanel': 'mixpanel.com', 'coursera': 'coursera.org',
  'benchling': 'benchling.com', 'chime': 'chime.com', 'lattice': 'lattice.com', 'checkr': 'checkr.com', 'navan': 'navan.com',
  'roku': 'roku.com', 'spotify': 'spotify.com', 'slack': 'slack.com', 'dropbox': 'dropbox.com', 'box': 'box.com',
  'atlassian': 'atlassian.com', 'github': 'github.com', 'gitlab': 'gitlab.com', 'datadog': 'datadoghq.com', 'splunk': 'splunk.com',
  'elastic': 'elastic.co', 'twitch': 'twitch.tv', 'bytedance': 'bytedance.com', 'tiktok': 'tiktok.com', 'openai': 'openai.com',
  'anthropic': 'anthropic.com', 'cohere': 'cohere.com', 'hugging face': 'huggingface.co', 'vercel': 'vercel.com', 'netlify': 'netlify.com',
  'heroku': 'heroku.com', 'digitalocean': 'digitalocean.com', 'linode': 'linode.com', 'fastly': 'fastly.com',
  'cloudinary': 'cloudinary.com', 'segment': 'segment.com', 'amplitude': 'amplitude.com', 'cockroach labs': 'cockroachlabs.com',
  'dbt labs': 'getdbt.com',
};

const KNOWN_DOMAINS = new Set(Object.values(DOMAINS));
const SUFFIX = /[,.]?\s+(inc|llc|ltd|corp|corporation|company|technologies|labs)\.?$/;

export function domainOf(company: string): string | null {
  const name = company.toLowerCase().trim();
  return DOMAINS[name] ?? DOMAINS[name.replace(SUFFIX, '')] ?? null;
}

export function isKnownDomain(domain: string): boolean {
  return KNOWN_DOMAINS.has(domain);
}
