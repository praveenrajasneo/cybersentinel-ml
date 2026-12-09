# CyberSentinel ML: Explainable Network Intrusion Classification in Java

## Abstract

This project develops a Java application that classifies synthetic network observations as normal or suspicious using logistic regression. Six aggregate features describe connection duration, packet count, transferred bytes, failed logins, destination-port diversity, and SYN ratio. The implementation includes numeric validation, deterministic stratified splitting, training-only preprocessing, gradient descent with L2 regularization, validation-based decision threshold selection, and held-out evaluation. A local dashboard displays predictions alongside exact additive feature contributions to the model's log-odds. On 481 held-out synthetic observations, the model achieved 80.25% accuracy, 69.51% precision, 71.70% recall, and 0.7059 F1. Because labels are generated from a probabilistic formula aligned with the chosen model family, these results demonstrate a reproducible software experiment rather than real-world security effectiveness.

## 1. Problem statement

Security telemetry often contains more observations than a person can inspect individually. A classifier can assign a triage score to aggregate observations, while an explanation can help a reviewer understand the model's decision. This academic prototype asks: **Can a small, transparent Java implementation learn a reproducible relationship between traffic features and synthetic suspicious labels, and expose its evaluation and explanations clearly?**

The scope is supervised binary classification. The project does not perform packet inspection, generate attacks, prevent intrusions, or infer malware families.

## 2. Objectives

1. Implement an ML classifier in Java without runtime ML libraries.
2. Validate numeric feature input and define explicit feature units.
3. Separate training, threshold selection, and test evaluation.
4. Report precision, recall, F1, false-positive rate, log loss, and confusion counts.
5. Explain each prediction through additive log-odds terms.
6. Deliver a local demonstration, automated tests, and a reproducible dataset.

## 3. System design

The data module loads the exact seven-column numeric CSV. The split module separates each class using seed 42 and assigns approximately 60%, 20%, and 20% to training, validation, and testing. The training module learns preprocessing parameters and regression coefficients using only training rows. The experiment module selects a threshold using validation F1 and computes test metrics once. The HTTP layer exposes inference and metrics on loopback. The browser renders form inputs, test metrics, a confusion matrix, and feature contributions.

The application uses Java 21, the JDK HTTP server, standard collections, and browser HTML/CSS/JavaScript. Runtime dependencies, a database, and external services are unnecessary. A JDK-only script supports offline compilation; Maven provides an additional packaging path.

## 4. Dataset and experimental design

The bundled data contains 2,400 generated observations. It contains no real user data or captured packets. Feature generation and the label formula are disclosed in [the dataset card](../data/README.md). Probabilistic labels create class overlap, so the same general feature pattern need not receive the same label.

| Partition | Rows | Use |
| --- | ---: | --- |
| Training | 1,439 | Learn means, scales, weights, and intercept |
| Validation | 480 | Choose threshold maximizing suspicious-class F1 |
| Test | 481 | Report final metrics |

The test set has 159 suspicious and 322 normal observations. An always-normal classifier therefore reaches 66.94% accuracy, but zero suspicious-class recall and F1. This baseline illustrates why accuracy alone is insufficient for the task.

The sample split is appropriate for independent synthetic rows. For real telemetry, related flows, hosts, or adjacent windows could cause leakage under a random split; time-based or group-based evaluation would be necessary.

## 5. Mathematical method

For feature `x_j`, use:

```text
t_j = ln(1 + x_j)
z_j = (t_j - mean_train_j) / std_train_j
```

The population standard deviation is calculated from training rows. A near-zero variance uses scale 1, preventing division by zero. The prediction is:

```text
s = b + sum_j(w_j z_j)
p = sigmoid(s) = 1 / (1 + exp(-s))
```

A numerically stable sigmoid implementation handles large positive and negative scores separately. The optimizer minimizes:

```text
J = -(1/n) sum_i[y_i ln(p_i) + (1-y_i) ln(1-p_i)]
    + (lambda/2) sum_j w_j²

dJ/dw_j = (1/n) sum_i[(p_i-y_i)z_ij] + lambda*w_j
dJ/db   = (1/n) sum_i[p_i-y_i]
```

The intercept is not regularized. Weights and intercept start at zero. Batch gradient descent uses **1,800 epochs**, **learning rate 0.08**, and **lambda 0.01**. These are fixed demonstration choices; there is no broad hyperparameter search or early stopping.

Validation checks thresholds 0.20 through 0.80 inclusive, in increments of 0.01. The highest F1 wins, and equal scores retain the first, lower threshold. The resulting threshold is **0.38**. A score at or above the threshold is classified as suspicious.

The exact contribution for feature `j` is `w_j*z_j`. The intercept plus these contributions reconstructs `s`; applying sigmoid reconstructs the model score. Contributions describe model behavior relative to the training mean. They are not causal evidence or independent probabilities.

## 6. Evaluation

Treat suspicious as the positive class:

```text
precision = TP / (TP + FP)
recall    = TP / (TP + FN)
F1        = 2TP / (2TP + FP + FN)
accuracy  = (TP + TN) / total
FPR       = FP / (FP + TN)
```

A zero denominator returns zero for the ratio metrics. Log loss clips scores to [1e-15, 1-1e-15] before taking logarithms and measures the unpenalized test prediction loss.

| Actual / predicted | Suspicious | Normal |
| --- | ---: | ---: |
| Suspicious | TP = 114 | FN = 45 |
| Normal | FP = 50 | TN = 272 |

| Metric | Model | Always-normal baseline |
| --- | ---: | ---: |
| Accuracy | 80.25% | 66.94% |
| Precision | 69.51% | 0% by zero-denominator convention |
| Recall | 71.70% | 0% |
| F1 | 0.7059 | 0 |
| False-positive rate | 15.53% | 0% |
| Log loss | 0.4167 | Not compared |

The model catches 114 of 159 suspicious rows and incorrectly flags 50 of 322 normal rows. The substantial false-positive rate would require investigation before any operational use. These single-split results have no confidence intervals and should not be generalized to a different generator or real network.

## 7. Validation and defensive design

The regression suite checks stable sigmoid extremes, a separable training example, constant columns, metric formulas, row immutability, split coverage and disjointness, repeatability, explanation reconstruction, and HTTP behavior. HTTP integration tests compare API results directly with model outputs and verify rejection of missing, non-finite, and duplicate inputs.

The server binds to numeric loopback, rejects unexpected Host values, does not grant CORS, and provides response security headers. It has no packet capture, outbound calls, command execution endpoints, or input persistence. Its lightweight single-server design, inline dashboard scripts, lack of authentication, and absent operational controls limit it to local demonstrations.

## 8. Limitations and future work

The synthetic labeling function is closely aligned with logistic regression on log-transformed features, so the experiment favors the model. It does not establish novelty or performance against sophisticated adversaries. No real traffic, independent attack ground truth, temporal drift, adversarial robustness, calibrated probabilities, attack-family classification, or external benchmark has been evaluated.

Future work could introduce an ethically sourced labeled dataset, a documented feature extraction pipeline, group/time splits, multiple seeds with uncertainty estimates, and comparisons against tree models. Failed-login and unique-port features would require telemetry aggregation beyond a single basic flow record. Additional work would be needed for calibration, drift monitoring, model persistence, access control, and a reviewed response policy.

## 9. Conclusion

CyberSentinel ML provides a functioning, explainable, reproducible Java classification pipeline with a local interface and automated checks. It meets the academic objective of demonstrating how an ML workflow can support cybersecurity triage on synthetic observations. Its conclusions are limited to the supplied experiment.

## References

1. [scikit-learn: logistic regression](https://scikit-learn.org/stable/modules/linear_model.html#logistic-regression), for classification and regularization background. No scikit-learn code or runtime is used.
2. [scikit-learn: common pitfalls and data leakage](https://scikit-learn.org/stable/common_pitfalls.html#data-leakage), for training-only preprocessing guidance.
3. [Canadian Institute for Cybersecurity, UNB: CIC-IDS2017](https://www.unb.ca/cic/datasets/ids-2017.html), a potential future dataset source. This project has not imported or evaluated that dataset.
