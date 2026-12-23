package dev.jobdog.backend.resume.evaluation;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

record ResumeSample(String person, int strength, String role, String template) {

    static List<ResumeSample> all() throws IOException {
        List<ResumeSample> samples = new ArrayList<>();
        for (Resource file : new PathMatchingResourcePatternResolver().getResources("classpath:resume-evaluation/*.txt")) {
            String[] name = file.getFilename().split("-");
            String[] parts = file.getContentAsString(StandardCharsets.UTF_8).split("\n", 2);
            samples.add(new ResumeSample(name[0], Integer.parseInt(name[1]), parts[0].replace("# role: ", "").trim(), parts[1]));
        }
        samples.sort(Comparator.comparing(ResumeSample::person).thenComparing(ResumeSample::strength));
        return samples;
    }

    String textFor(String fullName) {
        return template.replace("{{name}}", fullName)
                .replace("{{email}}", fullName.toLowerCase().replace(' ', '.') + "@example.com");
    }
}
