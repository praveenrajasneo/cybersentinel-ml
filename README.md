# CyberSentinel ML

**An explainable network intrusion classification project in Java 21, designed for academic demonstrations.**

CyberSentinel learns patterns from aggregate connection features and classifies a connection as normal or suspicious. It includes a logistic regression implementation, reproducible synthetic data, a browser dashboard, an inference API, evaluation metrics, regression tests, and an academic report.

> All supplied data is synthetic. Reported results demonstrate the implementation on this generator; they do not establish real-world intrusion detection performance. The application does not capture packets or block connections.

## Quick start

Install a **JDK 21** (both `java` and `javac` must be available). No runtime libraries, database, API keys, Python, or Maven are needed for the run scripts.

Run from the project folder in PowerShell:

```powershell
.\run.ps1 test
.\run.ps1 evaluate
.\run.ps1 serve
```

Open **http://127.0.0.1:8080**. Use the sample buttons, click **Analyze connection**, and inspect the score and feature contributions. Stop with **Ctrl+C**. A different port can be supplied with `.\run.ps1 serve 8090`.

On Linux/macOS:

```sh
sh run.sh test
sh run.sh evaluate
sh run.sh serve
```

Command-line predictions use this order: duration, packets, bytes, failed logins, unique ports, SYN ratio.

```powershell
.\run.ps1 predict '900,500,35000,18,180,0.95'
.\run.ps1 predict '1200,30,24000,0,2,0.1'
```

The examples produce scores of approximately **0.984** (suspicious) and **0.029** (normal), using a validation-selected threshold of **0.38**. Scores are not calibrated real-world attack probabilities.

### Optional Maven build

```sh
mvn test
mvn package
java -jar target/cybersentinel-ml-1.0.0.jar evaluate
java -jar target/cybersentinel-ml-1.0.0.jar serve
```

Run the JAR from the repository root: `data/traffic.csv` and `web/index.html` are external assets. Maven's test phase runs the dependency-free `TestSuite` through the exec plugin; the project does not use JUnit or Surefire test discovery. Maven downloads build plugins on first use.

## What you can demonstrate

- **AI/ML:** supervised binary classification, gradient descent, L2 regularization, training-only feature scaling, threshold selection, and held-out evaluation.
- **Cybersecurity:** aggregate traffic analysis, suspicious behavior triage, false-positive tradeoffs, strict input validation, and a local inference service.
- **Explainability:** each standardized feature contributes an exact additive term to the model's log-odds. The dashboard shows the direction and magnitude of these terms.
- **Reproducibility:** fixed generator and split seeds, committed dataset and results, and GitHub Actions checks.

## Architecture

```mermaid
flowchart LR
    G[Deterministic synthetic generator] --> C[Strict numeric CSV loader]
    C --> S[Stratified 60 / 20 / 20 split]
    S --> T[Training: log1p + scaling + logistic regression]
    T --> V[Validation: select threshold by F1]
    V --> E[Held-out test metrics]
    V --> I[Inference + feature contributions]
    I --> CLI[Command line]
    I --> API[Loopback HTTP API]
    API --> UI[Browser dashboard]
```

## Reproduced results

The included 2,400-row dataset produces 1,439 training rows, 480 validation rows, and 481 test rows. Small differences from exact percentages come from rounding each class separately.

| Held-out test metric | Result |
| --- | ---: |
| Accuracy | 80.25% |
| Precision, suspicious class | 69.51% |
| Recall, suspicious class | 71.70% |
| F1 | 0.7059 |
| False-positive rate | 15.53% |
| Log loss | 0.4167 |
| Always predict majority class: accuracy | 66.94% |

| Actual / predicted | Suspicious | Normal |
| --- | ---: | ---: |
| Suspicious | 114 | 45 |
| Normal | 50 | 272 |

These values are for one deterministic synthetic split. See [results/metrics.json](results/metrics.json) for machine-readable output and [the academic report](docs/ACADEMIC_REPORT.md) for methodology and limitations.

## Data schema

Each row represents one **synthetic aggregate observation window**. In a future real-data integration, all counts and ratios must use a consistent window and scope. Failed logins would require authentication telemetry, while port counts would require aggregation across flows; these are not available from every flow dataset.

| CSV field | Meaning | Accepted range |
| --- | --- | --- |
| `duration_ms` | Observation duration in milliseconds | 0–600,000 |
| `packets` | Packet count | Integer, 0–1,000,000 |
| `bytes` | Byte count | Integer, 0–1,000,000,000 |
| `failed_logins` | Failed authentication count | Integer, 0–10,000 |
| `unique_ports` | Unique destination-port count | Integer, 0–65,535 |
| `syn_ratio` | Fraction of packets with SYN flag | 0–1 |
| `label` | Normal = 0; suspicious = 1 | 0 or 1 |

NaN, infinity, negative values, missing columns, fractional counts, and out-of-range values are rejected. The CSV format intentionally accepts only unquoted numeric fields with the exact header; it is not a general CSV parser. At least 30 total rows and 10 rows per class are required. Evaluate another compatible dataset with:

```powershell
.\run.ps1 evaluate 'path/to/traffic.csv'
```

`serve` and `predict` use the bundled dataset. A model is trained in memory on every invocation; no serialized model artifact is loaded.

Regenerate the exact bundled data from the repository root:

```sh
java tools/GenerateData.java
```

See [the dataset card](data/README.md) for generation details and provenance.

## HTTP interface

The server binds to **127.0.0.1 only** and expects the numeric loopback host and selected port. Use `127.0.0.1`, not `localhost`.

| Method and route | Result |
| --- | --- |
| `GET /` | Dashboard |
| `GET /api/metrics` | Split counts, threshold, baseline, test metrics |
| `GET /api/predict?duration_ms=900&packets=500&bytes=35000&failed_logins=18&unique_ports=180&syn_ratio=0.95` | Classification, score, intercept, feature contributions |

The inference route requires exactly six unique feature keys. Invalid inputs return 400; unknown paths return 404; unsupported methods return 405. Responses use `no-store`, a content security policy, and `nosniff`. No CORS access is granted, and unexpected Host headers are rejected. Inference inputs are not saved by the application; GET parameters may still appear in browser history or external tooling. Use only non-sensitive aggregate examples.

## Repository map

```text
src/main/java/.../cybersentinel/
  Dataset.java             CSV schema and deterministic split
  LogisticRegression.java Training, scoring, additive explanations
  Evaluation.java          Confusion matrix and metrics
  Experiment.java          Train/validate/test orchestration
  Dashboard.java           Local HTTP server and validation
  Main.java                CLI entry point
src/test/java/.../TestSuite.java
data/                      Synthetic CSV and dataset card
web/index.html             Dashboard (no external assets)
tools/GenerateData.java     Reproducible data generator
docs/                      Academic report and viva/demo guide
results/metrics.json        Reproduced evaluation
.github/workflows/ci.yml    Java tests, Maven build, data reproduction
```

## Tests and scope

`run.ps1 test` / `sh run.sh test` verify numerical stability, learning a separable example, constant-feature handling, metric formulas, row isolation, split disjointness, deterministic training, explanation reconstruction, and real HTTP requests including invalid inputs. The synthetic performance floor is a regression check, not a benchmark claim.

The project deliberately stops at an educational prototype: no live traffic extraction, external threat intelligence, automatic response, authentication, trained-model persistence, or real-world validation. It cannot identify an attack family or detect every unseen attack. Review [SECURITY.md](SECURITY.md) before adapting it beyond a local demonstration.

## Academic materials

- [Project report: abstract, problem, methodology, formulas, results, limitations](docs/ACADEMIC_REPORT.md)
- [Five-minute demo and viva questions](docs/DEMO_AND_VIVA.md)
- [Website upload and GitHub Desktop publishing instructions](docs/PUBLISHING.md)

No student name, institution, supervisor, or approval is invented. Add your own cover page and follow your institution's rules for declaring assistance.

## References

Background references, not dependencies of this Java implementation:

1. [scikit-learn: logistic regression](https://scikit-learn.org/stable/modules/linear_model.html#logistic-regression) — classification and regularization background.
2. [scikit-learn: data leakage](https://scikit-learn.org/stable/common_pitfalls.html#data-leakage) — why preprocessing must be fitted only on training data.
3. [UNB: CIC-IDS2017](https://www.unb.ca/cic/datasets/ids-2017.html) — a possible future real-data research source. It is **not** used here and does not directly match this project's schema.

## License

MIT. See [LICENSE](LICENSE).
