package dev.jobdog.backend.job;

import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class MergedJobs {

    private final JobRepository jobs;

    public MergedJobs(JobRepository jobs) {
        this.jobs = jobs;
    }

    public Function<JobEntity, JobEntity> currentVersions(Collection<JobEntity> listings) {
        List<UUID> targets = listings.stream().map(JobEntity::getMergedInto).filter(Objects::nonNull).distinct().toList();
        Map<UUID, JobEntity> found = targets.isEmpty()
                ? Map.of()
                : jobs.findAllById(targets).stream().collect(Collectors.toMap(JobEntity::getId, Function.identity()));
        return job -> job.getMergedInto() == null ? job : found.getOrDefault(job.getMergedInto(), job);
    }

    public JobEntity currentVersion(JobEntity job) {
        return currentVersions(List.of(job)).apply(job);
    }
}
