#!/usr/bin/env python3
"""Earned Value report for the HoDoWo GitHub Project.

Reads the items of the organization Project (fields Status, Time estimated,
Time spend and Sprint) and calculates the Earned Value indicators with the
formulas of the IT Project Management course:

    Every Sprint of the Sprint 0 baseline has its own budget (its planned hours / total
    hours x BAC); the cumulative values are the sum of the Sprints.
    Sprint 0 itself (the planning that produced the BAC) has its own column for reference:
    its budget is its estimated hours x hourly rate and it is not in the cumulative values.

    PV  = % planned   x BAC     (Sprint 0 baseline, linear inside each Sprint)
    EV  = % completed x BAC     (estimated hours in Done / estimated hours of all the
                                 items of the Sprint, so EV never exceeds the budget)
    AC  = actual cost to date   (hours spent x hourly rate + hypothetical services)
    EAC = BAC / CPI    ETC = EAC - AC    VAC = BAC - EAC
    CPI = EV / AC      SPI = EV / PV

    A finished Sprint always ends with SPI = 1 once all its items are Done (EV = PV = its
    budget). "SPI at the Sprint end" shows how it really went: EV counts only the items
    closed by the last day of the Sprint (issue closedAt), PV is the whole budget.

Items in Done without "Time spend" make AC too low and CPI too high: the report
lists them under "Missing data" so they can be filled in on the board.

Output (in --out): README.md with the report, history.csv with one row per day
and ev.svg with PV, EV and AC over time. The report is also written to the
GitHub Actions run summary when GITHUB_STEP_SUMMARY is set.

Local test without GitHub:  python3 earned_value.py --items-json items.json --date 2026-10-21
"""
import argparse
import csv
import datetime as dt
import json
import os
import sys
import urllib.request
from xml.sax.saxutils import escape

QUERY = """
query($owner:String!, $num:Int!, $cursor:String) {
  organization(login:$owner) { projectV2(number:$num) {
    title
    items(first:100, after:$cursor) {
      pageInfo { hasNextPage endCursor }
      nodes {
        content {
          ... on Issue { number title closedAt }
          ... on PullRequest { number title closedAt }
          ... on DraftIssue { title }
        }
        fieldValues(first:30) { nodes {
          ... on ProjectV2ItemFieldNumberValue { number field { ... on ProjectV2FieldCommon { name } } }
          ... on ProjectV2ItemFieldTextValue { text field { ... on ProjectV2FieldCommon { name } } }
          ... on ProjectV2ItemFieldSingleSelectValue { name field { ... on ProjectV2FieldCommon { name } } }
          ... on ProjectV2ItemFieldIterationValue { title startDate duration field { ... on ProjectV2FieldCommon { name } } }
        } }
      }
    }
  } }
}
"""

HISTORY_COLUMNS = ["date", "pv", "ev", "ac", "bac", "eac", "etc", "vac", "cpi", "spi",
                   "hours_done_estimated", "hours_spent", "services"]


# ---------------------------------------------------------------- data access

def graphql(token, variables):
    body = json.dumps({"query": QUERY, "variables": variables}).encode()
    req = urllib.request.Request(
        "https://api.github.com/graphql", data=body,
        headers={"Authorization": "Bearer " + token, "Content-Type": "application/json"})
    with urllib.request.urlopen(req, timeout=60) as res:
        data = json.load(res)
    if data.get("errors"):
        raise RuntimeError(json.dumps(data["errors"], indent=1))
    return data["data"]


def fetch_items(token, owner, number):
    items, cursor = [], None
    while True:
        data = graphql(token, {"owner": owner, "num": number, "cursor": cursor})
        project = (data.get("organization") or {}).get("projectV2")
        if not project:
            raise RuntimeError("Project %s/%s not found or token without access" % (owner, number))
        page = project["items"]
        items += page["nodes"]
        if not page["pageInfo"]["hasNextPage"]:
            return items
        cursor = page["pageInfo"]["endCursor"]


def to_hours(value):
    if not value:
        return 0.0
    if value.get("number") is not None:
        return float(value["number"])
    try:
        return float(str(value.get("text") or "0").replace(",", "."))
    except ValueError:
        return 0.0


def normalise(node, fields, done_statuses):
    values = {}
    for v in (node.get("fieldValues") or {}).get("nodes") or []:
        if v and v.get("field"):
            values[v["field"]["name"]] = v
    content = node.get("content") or {}
    sprint = values.get(fields["sprint"]) or {}
    status = (values.get(fields["status"]) or {}).get("name") or ""
    start = None
    if sprint.get("startDate"):
        start = dt.date.fromisoformat(sprint["startDate"])
    return {
        "number": content.get("number"),
        # Day the issue was closed (UTC): tells if it was done by the end of its Sprint.
        "closed_on": dt.date.fromisoformat(content["closedAt"][:10]) if content.get("closedAt") else None,
        "title": content.get("title", ""),
        "status": status,
        "done": status in done_statuses,
        "estimate": to_hours(values.get(fields["estimate"])),
        "spent": to_hours(values.get(fields["spent"])),
        "sprint": sprint.get("title"),
        "sprint_start": start,
        "sprint_end": start + dt.timedelta(days=sprint["duration"]) if start else None,
    }


# ---------------------------------------------------------------- calculation

def planned_hours(baseline, day, only=None):
    """Hours of the Sprint 0 baseline that should be done by the end of `day`."""
    total = 0.0
    for sprint in baseline:
        if only and sprint["name"] != only:
            continue
        start = dt.date.fromisoformat(sprint["start"])
        end = dt.date.fromisoformat(sprint["end"])
        length = (end - start).days + 1
        elapsed = min(max((day - start).days + 1, 0), length)
        total += sprint["hours"] * elapsed / length
    return total


def services_cost(services, day, since=None):
    return sum(s["amount"] for s in services
               if dt.date.fromisoformat(s["date"]) <= day
               and (since is None or dt.date.fromisoformat(s["date"]) >= since))


def ratio(a, b):
    return a / b if b else None


def indicators(pv, ev, ac, bac):
    cpi, spi = ratio(ev, ac), ratio(ev, pv)
    eac = bac / cpi if (cpi and bac is not None) else None
    return {
        "pv": pv, "ev": ev, "ac": ac, "bac": bac, "cpi": cpi, "spi": spi, "eac": eac,
        "etc": eac - ac if eac is not None else None,
        "vac": bac - eac if eac is not None else None,
    }


def current_sprint(items, baseline, day):
    """Name and window of the Sprint that contains `day` (Project iteration first, then baseline)."""
    iterations = {(i["sprint"], i["sprint_start"], i["sprint_end"]) for i in items if i["sprint_start"]}
    for name, start, end in sorted(iterations, key=lambda x: x[1]):
        if start <= day < end:
            return name, start, end - dt.timedelta(days=1)
    past = [x for x in iterations if x[1] <= day]
    if past:
        name, start, end = max(past, key=lambda x: x[1])
        return name, start, end - dt.timedelta(days=1)
    for sprint in baseline:
        start, end = dt.date.fromisoformat(sprint["start"]), dt.date.fromisoformat(sprint["end"])
        if start <= day <= end:
            return sprint["name"], start, end
    return None, None, None


def at_the_end(in_sprint, estimated, end, day):
    """SPI on the last day of a finished Sprint and the items Done after it (None while it runs).

    PV on the last day is the whole budget, so SPI = estimated hours closed by then /
    estimated hours of the Sprint. Done items without a closing date count as on time.
    """
    if day <= end or not estimated:
        return None, []
    late = [i for i in in_sprint if i["done"] and i.get("closed_on") and i["closed_on"] > end]
    on_time = sum(i["estimate"] for i in in_sprint if i["done"]) - sum(i["estimate"] for i in late)
    return on_time / estimated, late


def sprint_of_service(service, baseline):
    """The baseline Sprint a service belongs to: the one containing its date; before
    the first Sprint it counts in the first one, after the last one in the last one."""
    when = dt.date.fromisoformat(service["date"])
    for sprint in baseline:
        if when <= dt.date.fromisoformat(sprint["end"]):
            return sprint["name"]
    return baseline[-1]["name"]


def window(items, name, base):
    """Dates of a Sprint: the Project iteration when the items have one, else the baseline."""
    for i in items:
        if i["sprint"] == name and i["sprint_start"]:
            return i["sprint_start"], i["sprint_end"] - dt.timedelta(days=1)
    return dt.date.fromisoformat(base["start"]), dt.date.fromisoformat(base["end"])


def calculate(items, cfg, day):
    bac, rate, total = cfg["bac"], cfg["hourly_rate"], cfg["total_hours"]
    baseline, services = cfg["baseline"], cfg["services"]

    # Only the Sprints of the Sprint 0 baseline (Sprint 1-3) belong to the BAC. Sprint 0
    # has its own column (see sprint_zero); items without a Sprint are reported apart.
    zero_cfg = cfg.get("sprint_0")
    zero_name = zero_cfg["name"] if zero_cfg else None
    planned_sprints = {b["name"] for b in baseline}
    excluded = [i for i in items if i["sprint"] not in planned_sprints and i["sprint"] != zero_name
                and (i["estimate"] or i["spent"])]
    zero_items = [i for i in items if zero_name and i["sprint"] == zero_name]
    items = [i for i in items if i["sprint"] in planned_sprints]

    sprints = []
    for base in baseline:
        name = base["name"]
        in_sprint = [i for i in items if i["sprint"] == name]
        estimated = sum(i["estimate"] for i in in_sprint)
        done_est = sum(i["estimate"] for i in in_sprint if i["done"])
        spent = sum(i["spent"] for i in in_sprint)
        planned_h = planned_hours(baseline, day, only=name)
        s_services = sum(sv["amount"] for sv in services
                         if dt.date.fromisoformat(sv["date"]) <= day and sprint_of_service(sv, baseline) == name)
        # Budget of the Sprint = its share of the BAC in the Sprint 0 baseline.
        s_bac = base["hours"] / total * bac
        pct_planned = planned_h / base["hours"] if base["hours"] else 0.0
        # % completed of the Sprint's own scope: the estimate of the board may be larger or
        # smaller than the baseline hours, but 100% done is always the whole budget.
        pct_done = done_est / estimated if estimated else 0.0
        values = indicators(pv=pct_planned * s_bac, ev=pct_done * s_bac,
                            ac=spent * rate + s_services, bac=s_bac)
        start, end = window(items, name, base)
        spi_end, late = at_the_end(in_sprint, estimated, end, day)
        values.update(
            spi_end=spi_end, late=late,
            name=name, start=start, end=end, items=len(in_sprint), started=day >= start, in_bac=True,
            open=[i for i in in_sprint if not i["done"]],
            hours_estimated=estimated, hours_done_estimated=done_est, hours_spent=spent,
            hours_planned=planned_h, hours_earned=pct_done * base["hours"], hours_baseline=base["hours"],
            pct_planned=pct_planned, pct_done=pct_done, services=s_services,
            # Done but no time spent: AC misses their cost, so CPI is too high.
            missing_spent=[i for i in in_sprint if i["done"] and i["estimate"] and not i["spent"]],
            # Done with time spent but no estimate: their work earns nothing. Items with
            # neither (parent issues whose hours are on their sub-issues) are not data errors.
            missing_estimate=[i for i in in_sprint if i["done"] and not i["estimate"] and i["spent"]])
        sprints.append(values)

    def total_of(key):
        return sum(sp[key] for sp in sprints)

    zero = sprint_zero(zero_items, zero_cfg, rate, day) if zero_cfg else None

    cumulative = indicators(pv=total_of("pv"), ev=total_of("ev"), ac=total_of("ac"), bac=bac)
    cumulative.update(
        hours_planned=total_of("hours_planned"), hours_earned=total_of("hours_earned"),
        hours_done_estimated=total_of("hours_done_estimated"), hours_estimated=total_of("hours_estimated"),
        hours_spent=total_of("hours_spent"), services=total_of("services"), excluded=excluded,
        missing_spent=[i for sp in sprints for i in sp["missing_spent"]],
        missing_estimate=[i for sp in sprints for i in sp["missing_estimate"]])
    current, _, _ = current_sprint(items, baseline, day)
    return cumulative, ([zero] if zero else []) + sprints, current


def sprint_zero(items, zero_cfg, rate, day):
    """Sprint 0 (planning, before the BAC): budget = its estimated hours x rate, planned
    linearly over its dates, no services. Shown as a column, never in the cumulative values."""
    name = zero_cfg["name"]
    estimated = sum(i["estimate"] for i in items)
    done_est = sum(i["estimate"] for i in items if i["done"])
    spent = sum(i["spent"] for i in items)
    start, end = window(items, name, zero_cfg)
    length = (end - start).days + 1
    pct_planned = min(max((day - start).days + 1, 0), length) / length if length > 0 else 1.0
    pct_done = done_est / estimated if estimated else 0.0
    s_bac = estimated * rate
    values = indicators(pv=pct_planned * s_bac, ev=pct_done * s_bac, ac=spent * rate, bac=s_bac)
    spi_end, late = at_the_end(items, estimated, end, day)
    values.update(
        spi_end=spi_end, late=late,
        name=name, start=start, end=end, items=len(items), started=day >= start, in_bac=False,
        open=[i for i in items if not i["done"]],
        hours_estimated=estimated, hours_done_estimated=done_est, hours_spent=spent,
        hours_planned=pct_planned * estimated, hours_earned=pct_done * estimated, hours_baseline=estimated,
        pct_planned=pct_planned, pct_done=pct_done, services=0.0,
        missing_spent=[i for i in items if i["done"] and i["estimate"] and not i["spent"]],
        missing_estimate=[i for i in items if i["done"] and not i["estimate"] and i["spent"]])
    return values


# ---------------------------------------------------------------- output

def eur(x):
    if x is None:
        return "–"
    s = "{:,.0f} €".format(abs(x))
    return ("−" + s) if x < 0 and s != "0 €" else s


def num(x):
    return "–" if x is None else "{:.2f}".format(x)


def reliable_cpi(values):
    """CPI is only meaningful when the items in Done have their time spent."""
    return not values["missing_spent"]


def reading(cum):
    notes = []
    if cum["cpi"] is not None:
        if reliable_cpi(cum):
            notes.append("CPI {}: {}".format(num(cum["cpi"]),
                         "under budget (the completed work cost less than planned)" if cum["cpi"] >= 1
                         else "over budget (the completed work cost more than planned)"))
        else:
            missing = cum["missing_spent"]
            notes.append("CPI {} is **not reliable yet**: {} items in Done ({:g} h estimated) have no "
                         "\"Time spend\", so AC is too low and CPI, EAC, ETC and VAC too optimistic. "
                         "Fill them in (list under \"Missing data\").".format(
                             num(cum["cpi"]), len(missing), round(sum(i["estimate"] for i in missing), 1)))
    if cum["spi"] is not None:
        notes.append("SPI {}: {}".format(num(cum["spi"]),
                     "ahead of or on schedule" if cum["spi"] >= 1 else "behind schedule"))
    if cum["vac"] is not None and reliable_cpi(cum):
        notes.append("VAC {}: {}".format(eur(cum["vac"]),
                     "saving money" if cum["vac"] >= 0 else "the project would end over the Sprint 0 budget"))
    return notes


def cumulative_hours(cum, cfg):
    """Hours behind each cumulative value. PV and EV are hours of the baseline (planned and
    earned), AC the hours spent; EAC, ETC and VAC use the CPI in hours, so ETC = EAC − AC
    holds in hours too (services are only in the euro values)."""
    total = cfg["total_hours"]
    h = {"pv": cum["hours_planned"], "ev": cum["hours_earned"], "ac": cum["hours_spent"], "bac": total}
    cpi_h = ratio(cum["hours_earned"], cum["hours_spent"])
    if cpi_h:
        h["eac"] = total / cpi_h
        h["etc"] = h["eac"] - cum["hours_spent"]
        h["vac"] = total - h["eac"]
    return h


def item_line(i, extra):
    return "  - #{} {} – {}".format(i["number"] or "", i["title"], extra)


def report(cum, sprints, current, cfg, day, generated):
    rows = [
        ("PV", "Planned Value", "% planned × BAC", "pv"),
        ("EV", "Earned Value", "% completed × BAC", "ev"),
        ("AC", "Actual Cost", "hours spent × rate + services", "ac"),
        ("BAC", "Budget at Completion", "Sprint 0 estimate (Sprint: its planned share)", "bac"),
        ("EAC", "Estimate at Completion", "BAC / CPI", "eac"),
        ("ETC", "Estimate to Complete", "EAC − AC", "etc"),
        ("VAC", "Variance at Completion", "BAC − EAC", "vac"),
        ("CPI", "Cost Performance Index", "EV / AC", "cpi"),
        ("SPI", "Schedule Performance Index", "EV / PV", "spi"),
        ("SPI (end)", "SPI at the Sprint end", "EV closed by the last day / PV", "spi_end"),
    ]
    heads = [sp["name"] + (" (current)" if sp["name"] == current else "") for sp in sprints]
    out = ["# Earned Value – HoDoWo", "",
           "Status on **{}** (generated {} UTC).".format(day, generated), "",
           "| KPI | Name | Formula | {} | Cumulative | Hours (cumulative) |".format(" | ".join(heads)),
           "|---|---|---|{}---:|---:|".format("---:|" * len(sprints))]
    hours = cumulative_hours(cum, cfg)
    for kpi, name, formula, key in rows:
        fmt = num if key in ("cpi", "spi", "spi_end") else eur
        cells = []
        for sp in sprints:
            value = sp[key] if sp["started"] or key == "bac" else None
            cell = fmt(value)
            if key in ("cpi", "eac", "etc", "vac") and value is not None and not reliable_cpi(sp):
                cell += " ⚠"
            cells.append(cell)
        total_cell = fmt(cum.get(key))
        if key in ("cpi", "eac", "etc", "vac") and cum[key] is not None and not reliable_cpi(cum):
            total_cell += " ⚠"
        h = hours.get(key)
        h_val = "–" if h is None else "{:,.1f} h".format(h).replace("-", "−")
        if key in ("eac", "etc", "vac") and h is not None and not reliable_cpi(cum):
            h_val += " ⚠"
        out.append("| **{}** | {} | {} | {} | {} | {} |".format(
            kpi, name, formula, " | ".join(cells), total_cell, h_val))
    if any(not sp["in_bac"] for sp in sprints):
        out += ["", "Sprint 0 is the planning that produced the BAC: its budget is its estimated hours × "
                "{} €/h and it is not in the cumulative values.".format(cfg["hourly_rate"])]
    if any(sp["missing_spent"] for sp in sprints):
        out += ["", "⚠ = calculated with missing \"Time spend\": see \"Missing data\"."]

    total = cfg["total_hours"]
    out += ["", "## Reading", ""] + ["- " + n for n in reading(cum)]
    for sp in sprints:
        if sp["started"] and sp["vac"] is not None and reliable_cpi(sp):
            out.append("- {}: budget {} ({}), EAC {} with its CPI, so VAC {} ({}).".format(
                sp["name"], eur(sp["bac"]), "its share of the BAC" if sp["in_bac"] else "its estimated hours, outside the BAC",
                eur(sp["eac"]), eur(sp["vac"]),
                "saving money" if sp["vac"] >= 0 else "over the Sprint budget"))

    out += ["", "## Sprints", "",
            "| Sprint | Dates | Items | Estimated | Done (estimated) | % completed | % planned | Spent | Done without time spent | Done after the end |",
            "|---|---|---:|---:|---:|---:|---:|---:|---:|---:|"]
    for sp in sprints:
        late = "{} ({:.1f} h)".format(len(sp["late"]), sum(i["estimate"] for i in sp["late"])) if sp["late"] else "0"
        out.append("| {} | {} → {} | {} | {:.1f} h | {:.1f} h | {:.1%} | {:.1%} | {:.1f} h | {} | {} |".format(
            sp["name"], sp["start"], sp["end"], sp["items"], sp["hours_estimated"], sp["hours_done_estimated"],
            sp["pct_done"], sp["pct_planned"], sp["hours_spent"], len(sp["missing_spent"]),
            late if sp["spi_end"] is not None else "–"))
    out += ["", "A finished Sprint ends with SPI 1.00 once all its items are Done: \"SPI (end)\" counts only "
            "the items closed by its last day, so it shows if the Sprint finished late."]
    for sp in sprints:
        if sp["late"]:
            out.append("- {}: done after {}:".format(sp["name"], sp["end"]))
            for i in sorted(sp["late"], key=lambda x: (x["closed_on"], x["number"] or 0)):
                out.append(item_line(i, "closed {} ({:g} h estimated)".format(i["closed_on"], i["estimate"])))

    out += ["", "## Inputs", "",
            "- BAC: {} (total cost estimated in Sprint 0), {} h planned for the whole project; "
            "each Sprint's budget is its baseline hours / {} h × BAC.".format(eur(cfg["bac"]), total, total),
            "- % planned: {:.1f} h of the Sprint 0 baseline by {} → {:.1%}.".format(
                cum["hours_planned"], day, cum["hours_planned"] / total),
            "- % completed (per Sprint): estimated hours of the items in {} / estimated hours of all the "
            "items of the Sprint. Overall {:.1f} h of the baseline earned → {:.1%}.".format(
                " / ".join(cfg["done_statuses"]), cum["hours_earned"], cum["hours_earned"] / total),
            "- AC: {:.1f} h spent × {} €/h + {} of services.".format(cum["hours_spent"], cfg["hourly_rate"], eur(cum["services"])),
            "- " + cfg["services_note"]]
    if cum["excluded"]:
        out += ["- Not counted (outside {}): {} items, {:g} h estimated, {:g} h spent.".format(
            ", ".join(b["name"] for b in cfg["baseline"]), len(cum["excluded"]),
            sum(i["estimate"] for i in cum["excluded"]), sum(i["spent"] for i in cum["excluded"]))]
        for i in sorted(cum["excluded"], key=lambda x: x["number"] or 0):
            out.append(item_line(i, "{} ({:g} h estimated, {:g} h spent)".format(
                i["sprint"] or "no Sprint", i["estimate"], i["spent"])))

    if any(sp["missing_spent"] or sp["missing_estimate"] for sp in sprints):
        out += ["", "## Missing data", ""]
        for sp in sprints:
            if sp["missing_spent"]:
                out.append("- {}: in Done without \"Time spend\" ({} items):".format(sp["name"], len(sp["missing_spent"])))
                for i in sorted(sp["missing_spent"], key=lambda x: x["number"] or 0):
                    out.append(item_line(i, "{:g} h estimated".format(i["estimate"])))
            if sp["missing_estimate"]:
                out.append("- {}: in Done without \"Time estimated\", they earn nothing ({} items):".format(
                    sp["name"], len(sp["missing_estimate"])))
                for i in sorted(sp["missing_estimate"], key=lambda x: x["number"] or 0):
                    out.append(item_line(i, "{:g} h spent".format(i["spent"])))

    now = next((sp for sp in sprints if sp["name"] == current), None)
    if now and now["open"]:
        out += ["", "## {} ({} → {}): open items".format(now["name"], now["start"], now["end"]), ""]
        for i in sorted(now["open"], key=lambda x: (x["status"], x["number"] or 0)):
            out.append(item_line(i, "{} ({:g} h estimated, {:g} h spent)".format(
                i["status"] or "no status", i["estimate"], i["spent"])))
    out += ["", "![PV, EV and AC over time](ev.svg)", ""]
    return "\n".join(out)


def update_history(path, cum, day):
    rows = []
    if os.path.exists(path):
        with open(path, newline="") as f:
            rows = [r for r in csv.DictReader(f) if r["date"] != str(day)]
    row = {k: ("" if cum.get(k) is None else round(cum[k], 4)) for k in HISTORY_COLUMNS if k != "date"}
    row["date"] = str(day)
    rows.append(row)
    rows.sort(key=lambda r: r["date"])
    with open(path, "w", newline="") as f:
        w = csv.DictWriter(f, fieldnames=HISTORY_COLUMNS)
        w.writeheader()
        w.writerows(rows)
    return rows


def chart(rows, cfg):
    pts = [(dt.date.fromisoformat(r["date"]), float(r["pv"] or 0), float(r["ev"] or 0), float(r["ac"] or 0)) for r in rows]
    first = dt.date.fromisoformat(cfg["baseline"][0]["start"])
    last = dt.date.fromisoformat(cfg["baseline"][-1]["end"])
    W, H, L, R, T, B = 900, 420, 70, 30, 60, 50
    ymax = max([p[k] for p in pts for k in (1, 2, 3)] + [1]) * 1.15
    span = max((last - first).days, 1)

    def X(d): return L + (d - first).days / span * (W - L - R)
    def Y(v): return T + (1 - v / ymax) * (H - T - B)

    o = ['<svg xmlns="http://www.w3.org/2000/svg" width="%d" height="%d" font-family="sans-serif" font-size="12">' % (W, H),
         '<rect width="100%" height="100%" fill="white"/>',
         '<text x="%d" y="26" font-size="17" font-weight="bold">Earned Value – cumulative</text>' % L]
    for i in range(6):
        v = ymax * i / 5
        o.append('<line x1="%d" y1="%.1f" x2="%d" y2="%.1f" stroke="#eee"/>' % (L, Y(v), W - R, Y(v)))
        o.append('<text x="%d" y="%.1f" text-anchor="end">%s</text>' % (L - 8, Y(v) + 4, escape(eur(v))))
    for sprint in cfg["baseline"]:
        x = X(dt.date.fromisoformat(sprint["start"]))
        o.append('<line x1="%.1f" y1="%d" x2="%.1f" y2="%d" stroke="#ddd" stroke-dasharray="3 3"/>' % (x, T, x, H - B))
        o.append('<text x="%.1f" y="%d" fill="#777">%s</text>' % (x + 4, H - B + 18, escape(sprint["name"])))
    colors = {1: ("#8250df", "PV"), 2: ("#2da44e", "EV"), 3: ("#cf222e", "AC")}
    for k, (color, label) in colors.items():
        line = " ".join("%.1f,%.1f" % (X(p[0]), Y(p[k])) for p in pts)
        o.append('<polyline points="%s" fill="none" stroke="%s" stroke-width="3"/>' % (line, color))
        for p in pts[-1:]:
            o.append('<circle cx="%.1f" cy="%.1f" r="4" fill="%s"/>' % (X(p[0]), Y(p[k]), color))
        o.append('<text x="%d" y="26" fill="%s" font-weight="bold">● %s</text>' % (W - R - 180 + 60 * (k - 1), color, label))
    o.append('</svg>')
    return "\n".join(o)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--config", required=True)
    ap.add_argument("--out", required=True)
    ap.add_argument("--date", help="status date (YYYY-MM-DD), default today in UTC")
    ap.add_argument("--items-json", help="read raw Project items from a file instead of GitHub")
    args = ap.parse_args()

    cfg = json.load(open(args.config))
    now = dt.datetime.now(dt.timezone.utc).replace(microsecond=0)
    day = dt.date.fromisoformat(args.date) if args.date else now.date()

    if args.items_json:
        raw = json.load(open(args.items_json))
    else:
        token = os.environ.get("GH_TOKEN")
        if not token:
            sys.exit("GH_TOKEN is not set (use the PROJECT_TOKEN secret)")
        raw = fetch_items(token, os.environ["OWNER"], int(os.environ["PROJECT_NUMBER"]))
    items = [normalise(n, cfg["fields"], cfg["done_statuses"]) for n in raw]
    if not items:
        sys.exit("The Project returned no items")

    cum, sprints, current = calculate(items, cfg, day)
    os.makedirs(args.out, exist_ok=True)
    rows = update_history(os.path.join(args.out, "history.csv"), cum, day)
    with open(os.path.join(args.out, "ev.svg"), "w") as f:
        f.write(chart(rows, cfg))
    text = report(cum, sprints, current, cfg, day, now.strftime("%Y-%m-%d %H:%M"))
    with open(os.path.join(args.out, "README.md"), "w") as f:
        f.write(text)
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with open(summary, "a") as f:
            f.write(text.replace("![PV, EV and AC over time](ev.svg)", ""))
    print(text)


if __name__ == "__main__":
    main()
