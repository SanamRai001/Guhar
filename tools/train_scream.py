# Run in Google Colab. Upload sounds.zip containing two folders: scream/ and other/ (wav or mp3).
import csv, glob, zipfile, joblib, librosa, numpy as np, tensorflow_hub as hub
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import StratifiedGroupKFold, cross_val_predict
from sklearn.metrics import classification_report

zipfile.ZipFile("sounds.zip").extractall("data")
model = hub.load("https://tfhub.dev/google/yamnet/1")
names = [r["display_name"] for r in csv.DictReader(open(model.class_map_path().numpy().decode()))]
SCREAM = names.index("Screaming")

X, y, groups, peak, labels = [], [], [], [], []
files = sorted(glob.glob("data/**/scream/*.*", recursive=True) +
               glob.glob("data/**/other/*.*", recursive=True))
for i, f in enumerate(files):
    wav, _ = librosa.load(f, sr=16000, mono=True)
    wav = np.pad(wav, (0, max(0, 16000 - len(wav))))
    scores, emb, _ = model(wav)
    label = int(f.split("/")[-2] == "scream")
    loud = scores.numpy()[:, SCREAM]
    peak.append(loud.max()); labels.append(label)
    # For scream clips, train only on the frames that sound most like a scream.
    keep = loud >= np.percentile(loud, 50) if label else np.ones(len(loud), bool)
    for e in emb.numpy()[keep]:
        X.append(e); y.append(label); groups.append(i)

peak, labels = np.array(peak), np.array(labels)
print(f"{labels.sum()} scream clips, {(labels == 0).sum()} other clips\n")
print("YAMNet as it is (best score in each clip):")
for t in (0.1, 0.2, 0.35, 0.5, 0.7):
    print(f"  threshold {t}: caught {np.mean(peak[labels == 1] >= t):.0%} of screams, "
          f"false alarm on {np.mean(peak[labels == 0] >= t):.0%} of other clips")

clf = LogisticRegression(max_iter=2000, class_weight="balanced")
pred = cross_val_predict(clf, X, y, groups=groups, cv=StratifiedGroupKFold(5))
print("\nTrained classifier, tested on clips it did not see (per audio frame):")
print(classification_report(y, pred, target_names=["other", "scream"]))
joblib.dump(clf.fit(X, y), "scream_head.joblib")
