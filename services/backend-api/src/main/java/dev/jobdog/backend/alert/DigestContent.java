package dev.jobdog.backend.alert;

import dev.jobdog.backend.job.JobEntity;

import java.util.List;
import java.util.Map;

record DigestContent(String subject, String body) {

    private static final int MOST_JOBS_SHOWN = 30;

    record ClosedJob(String title, String company) {
    }

    static DigestContent of(Map<String, List<JobEntity>> jobsByAlert, List<ClosedJob> closed, String siteUrl) {
        int total = jobsByAlert.values().stream().mapToInt(List::size).sum();
        StringBuilder body = new StringBuilder();
        int shown = 0;
        for (Map.Entry<String, List<JobEntity>> alert : jobsByAlert.entrySet()) {
            if (shown == MOST_JOBS_SHOWN) {
                break;
            }
            body.append(oneLine(alert.getKey())).append("\n\n");
            for (JobEntity job : alert.getValue().subList(0, Math.min(alert.getValue().size(), MOST_JOBS_SHOWN - shown))) {
                body.append(oneLine(job.getTitle())).append(", ").append(oneLine(job.getCompany()));
                if (job.getLocation() != null && !job.getLocation().isBlank()) {
                    body.append(" (").append(oneLine(job.getLocation())).append(')');
                }
                body.append('\n').append(siteUrl).append("/jobs/").append(job.getId()).append("\n\n");
                shown++;
            }
        }
        if (total > shown) {
            body.append(total - shown).append(" more match your alerts. See them at ").append(siteUrl).append("\n\n");
        }
        if (!closed.isEmpty()) {
            body.append("Jobs you saved that have closed\n\n");
            closed.forEach(job -> body.append(oneLine(job.title())).append(", ").append(oneLine(job.company())).append('\n'));
            body.append('\n').append("See your saved jobs: ").append(siteUrl).append("/saved\n\n");
        }
        return new DigestContent(subject(total, closed.size()), body.toString());
    }

    private static String subject(int jobs, int closed) {
        if (jobs > 0) {
            return jobs == 1 ? "1 new job matches your alerts" : jobs + " new jobs match your alerts";
        }
        return closed == 1 ? "A job you saved has closed" : closed + " jobs you saved have closed";
    }

    private static String oneLine(String value) {
        return value.replaceAll("\\s+", " ").strip();
    }
}
