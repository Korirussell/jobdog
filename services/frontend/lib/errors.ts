export function messageFrom(failure: unknown): string {
  return failure instanceof Error && failure.message ? failure.message : 'Something went wrong. Please try again.';
}
