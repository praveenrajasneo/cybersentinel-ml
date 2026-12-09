# Synthetic dataset card

**Name:** CyberSentinel synthetic traffic v1. **Rows:** 2,400. **Generator seed:** 2026. **Provenance:** generated entirely by `tools/GenerateData.java` in this repository. No data was collected from a person, network, company, or public intrusion dataset. The CSV and generator are covered by the repository's MIT license.

Features approximate aggregate traffic observations, but the generator does not simulate a network protocol. Duration and packet counts are sampled from capped log-normal distributions. Bytes are derived from packets and a varying packet-size factor. Failed logins and unique ports use mixtures that favor small values. SYN ratio is uniform on [0,1).

Labels are Bernoulli draws whose probability is sigmoid of:

```text
-4.1 + 1.15 log(1 + failed_logins)
     + 0.85 log(1 + unique_ports)
     + 3.20 log(1 + syn_ratio)
     - 0.10 log(1 + bytes)
```

This formula intentionally favors the chosen model family and is not an empirically established attack rule. Random labels create overlap: some high-signal rows are labeled normal, and some low-signal rows are labeled suspicious. Duration and packet count do not have direct terms in the labeling formula, though packet count correlates with bytes.

The generator rounds duration to three decimal places and SYN ratio to six in the CSV. It samples a label using the original generated values before rounding. Java's `Random` and fixed seed make regeneration deterministic with the provided generator. Line endings are normalized to LF.

**Intended use:** learning data pipelines, optimization, classification metrics, and model explanations. **Unsuitable uses:** deployment decisions, claims of attack coverage, comparing products, estimating a real network's attack prevalence, or presenting the results as a public-dataset benchmark.

Use `java tools/GenerateData.java` from the root to reproduce the CSV. Do not modify the held-out test set while tuning the experiment. For real data, define time-window aggregation and label provenance first; split by time or source as appropriate to avoid related flows crossing partitions.
