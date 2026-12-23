# Resume review evaluation

Checks three things about the resume score, using the same code as production:

1. How much the score changes when the same resume is reviewed five times.
2. Whether a stronger version of the same person's resume scores higher.
3. Whether changing only the name changes the score.

The 20 resumes in `services/backend-api/src/test/resources/resume-evaluation` are invented: five people, each at four strengths.

## Cost

130 requests to `gpt-4o-mini`: 100 for the spread and order, 30 for the names. At $0.15 per million input tokens and $0.60 per
million output tokens (OpenAI's list price, checked December 2026), and an estimated 1,900 tokens in and 1,200 out for each request,
that is about $0.13. A retry can double a request, so set aside $0.30.

## Run it

In GitHub: add a repository secret named `OPENAI_API_KEY`, then start the Resume evaluation workflow from the Actions tab. Each start costs
the amount above.

Or from `services/backend-api`, with your own key:

```
RUN_PAID_RESUME_EVALUATION=yes OPENAI_API_KEY=... mvn -B test -Dtest=ResumeEvaluation
```

The summary is printed at the end, and every score is in `target/resume-evaluation.csv`.

## After it runs

The score is shown as a range of 5 points either side (`ScorePart.UNCERTAINTY`). That number is a starting guess, not a measurement.
If the widest spread is more than 10 points, raise it.
