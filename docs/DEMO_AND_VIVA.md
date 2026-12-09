# Demo and viva guide

## Five-minute demonstration

1. **Purpose (30 seconds):** Explain that the project classifies synthetic aggregate network observations for security triage. The demonstration does not inspect a real network.
2. **Run (45 seconds):** Execute `./run.ps1 test`, then `./run.ps1 serve`. Open `http://127.0.0.1:8080`.
3. **Predictions (60 seconds):** Load the low-risk example and analyze it. Repeat with the high-risk example. The score changes from about 0.029 to 0.984, crossing the selected threshold of 0.38.
4. **Explanation (60 seconds):** Show failed-logins and unique-ports contributions in the high-risk example. Explain the intercept, transformed/scaled features, additive log-odds, and sigmoid.
5. **Evaluation (60 seconds):** Show the confusion matrix. Explain 114 detected suspicious rows, 45 missed rows, and 50 false alerts. Compare 80.25% accuracy with the 66.94% majority baseline, then explain why recall and F1 matter.
6. **Limitations (45 seconds):** Discuss the disclosed synthetic label rule, overlapping labels, lack of calibration, and need for real-data/time-based validation.

## Likely questions

**Where is the AI in this project?**
The training algorithm learns coefficients from labeled examples by minimizing a regularized classification loss. The application uses those learned coefficients for new inputs. It is supervised machine learning, not a language model.

**Why logistic regression?**
It is a compact, interpretable baseline. Its score decomposes exactly into feature contributions. It cannot express arbitrary nonlinear interactions, and the generator deliberately aligns with its feature space.

**Why use log1p?**
Counts have a wide range and skewed distributions. The transform compresses scale and accepts zero. Its benefit here is a design choice, not a demonstrated universal improvement.

**Why separate validation and test data?**
Validation selects the decision threshold. Test data measures the selected system. Repeatedly adjusting the design based on test results would make the test results optimistic.

**How do you prevent preprocessing leakage?**
Only training rows determine feature means and scales. Validation and test inputs reuse those values. This is visible in `LogisticRegression.fit` and `Experiment.run`.

**Why is the threshold not 0.5?**
The validation set's best suspicious-class F1 on the fixed grid occurs at 0.38. This demonstrates a precision/recall tradeoff; a real system would select an operating point according to alert capacity and error costs.

**Are the probabilities trustworthy?**
They are logistic model scores fitted on synthetic data. No independent calibration study has been performed, so they should not be interpreted as verified real-world attack probabilities.

**Is this anomaly detection?**
It is binary supervised classification with both normal and suspicious labels. It is not a one-class anomaly detector or a guarantee of detecting unseen attacks.

**Can it detect DDoS, brute force, and scans?**
The feature names are relevant to traffic analysis, but the labels do not identify real attack types. The project cannot claim coverage of those attacks without a suitable labeled evaluation.

**Why not use real data immediately?**
Synthetic data makes distribution assumptions and label generation inspectable and reproducible. Real validation remains necessary. Public datasets require schema mapping and careful splits, and some chosen features need additional telemetry.

**What happens on invalid input?**
The CSV loader and inference API reject non-finite numbers, negatives, values above bounds, fractional counts, and incorrect feature counts. The API rejects missing and duplicated fields.

**What is the computational cost?**
For n rows, d features, and E epochs, batch training is O(E*n*d). The transformed training matrix uses O(n*d) memory. Prediction is O(d). Here d = 6.

**What would you improve next?**
Define a real telemetry window, obtain appropriate labeled data, evaluate time/group splits, compare baselines over multiple seeds, calibrate scores, and add monitoring and access controls before considering any deployment.
