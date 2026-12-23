"""Usage: python3 sample.py sample.csv [--api https://api.jobdog.dev] [--size 200] [--seed 1]"""
import argparse
import csv
import json
import random
import time
import urllib.parse
import urllib.request

PAGE_SIZE = 100
TABS = {"internships": "INTERN", "new grad": "NEW_GRAD_COHORT,ENTRY_LEVEL_OPEN"}
LABELS = ["early_career", "software", "us_or_remote", "eligibility_correct"]
FACTS = ["job_id", "tab", "company", "title", "location", "eligibility_shown", "apply_url", "jobdog_url"]
FLAGS = {
    "noSponsorship": "no sponsorship",
    "citizenshipRequired": "US citizenship",
    "clearanceRequired": "clearance",
    "advancedDegree": "advanced degree",
}


def fetch_page(api, entry_types, page):
    query = urllib.parse.urlencode({"entryTypes": entry_types, "roles": "SOFTWARE", "page": page, "size": PAGE_SIZE})
    request = urllib.request.Request(f"{api}/api/v1/jobs?{query}", headers={"User-Agent": "jobdog-accuracy-sample"})
    with urllib.request.urlopen(request, timeout=30) as response:
        return json.load(response)


def fetch_tab(api, tab):
    jobs, page = [], 0
    while True:
        data = fetch_page(api, TABS[tab], page)
        jobs += [to_row(tab, job) for job in data["items"]]
        page += 1
        if not data["items"] or page * PAGE_SIZE >= data["total"]:
            return jobs
        time.sleep(1)


def as_text(value):
    value = str(value or "")
    return "'" + value if value[:1] in "=+-@\t\r" else value


def to_row(tab, job):
    eligibility = job.get("eligibility")
    shown = "not sent by the API" if eligibility is None else (
        ", ".join(label for flag, label in FLAGS.items() if eligibility.get(flag)) or "nothing shown")
    row = dict(zip(FACTS, map(as_text, [
        job["jobId"], tab, job["company"], job["title"], job["location"], shown, job["applyUrl"],
        f"https://jobdog.dev/jobs/{job['jobId']}"])))
    return row | {label: "" for label in LABELS} | {"notes": ""}


def main():
    parser = argparse.ArgumentParser(description="Draw live jobs into a sheet for a person to label yes or no.")
    parser.add_argument("output")
    parser.add_argument("--api", default="https://api.jobdog.dev")
    parser.add_argument("--size", type=int, default=200)
    parser.add_argument("--seed", type=int, default=1)
    options = parser.parse_args()

    jobs = list({row["job_id"]: row for tab in TABS for row in fetch_tab(options.api, tab)}.values())
    sample = random.Random(options.seed).sample(jobs, min(options.size, len(jobs)))
    with open(options.output, "x", newline="", encoding="utf-8") as file:
        writer = csv.DictWriter(file, FACTS + LABELS + ["notes"])
        writer.writeheader()
        writer.writerows(sample)
    print(f"Wrote {len(sample)} of {len(jobs)} live jobs to {options.output}. Fill the last columns with yes or no.")


if __name__ == "__main__":
    main()
