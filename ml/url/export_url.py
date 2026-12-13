import json, joblib
clf = joblib.load("ml/url/model/url_model.joblib")
trees = []
for e in clf.estimators_:
    t = e.tree_
    trees.append({
        "l": t.children_left.tolist(), "r": t.children_right.tolist(),
        "f": t.feature.tolist(), "t": [round(x, 4) for x in t.threshold.tolist()],
        "p": [float(v[0][1] / v[0].sum()) if v[0].sum() > 0 else 0.0 for v in t.value],
    })
json.dump(trees, open("ml/url/model/url_model.json", "w"))
print("Exported", len(trees), "trees")
