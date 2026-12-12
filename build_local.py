# -*- coding: utf-8 -*-
"""sanr-carpet 一键构建：javac 直编 -> 打 jar -> 产物校验。"""
import json
import shutil
import subprocess
from pathlib import Path
import zipfile

ROOT = Path(__file__).resolve().parent
MC_BASE = Path("F:/桌面/桌面/.minecraft/versions/26.2-Fabric 0.19.5")
MC_JAR = MC_BASE / "26.2-Fabric 0.19.5.jar"
LIBS = Path("F:/桌面/桌面/.minecraft/libraries")
MODS = MC_BASE / "mods"
SRC = ROOT / "src" / "main" / "java"
RES = ROOT / "src" / "main" / "resources"
CLASSES = ROOT / "build" / "classes"
# 版本号从 fabric.mod.json 读，避免文件名和实际版本脱节
MOD_VERSION = json.loads((RES / "fabric.mod.json").read_text(encoding="utf-8"))["version"]
JAR_OUT = ROOT / "build" / "libs" / f"sanr-carpet-{MOD_VERSION}.jar"

CARPET_JAR = next(p for p in MODS.glob("*.jar") if p.name.startswith("[地毯] fabric-carpet-"))
FAPI_JAR = next(MODS.glob("fabric-api-*.jar"))
DEPS = ROOT / ".deps"


def prepare():
    DEPS.mkdir(parents=True, exist_ok=True)
    if not any(DEPS.glob("*.jar")):
        with zipfile.ZipFile(FAPI_JAR) as z:
            for name in z.namelist():
                if name.startswith("META-INF/jars/") and name.endswith(".jar"):
                    (DEPS / Path(name).name).write_bytes(z.read(name))
    return [MC_JAR, CARPET_JAR, FAPI_JAR] + sorted(DEPS.glob("*.jar")) + sorted(LIBS.rglob("*.jar"))


def main():
    classpath = prepare()
    shutil.rmtree(CLASSES, ignore_errors=True)
    CLASSES.mkdir(parents=True, exist_ok=True)
    sources = sorted(SRC.rglob("*.java"))
    argfile = ROOT / "build" / "javac.args"
    argfile.parent.mkdir(parents=True, exist_ok=True)
    cp = ";".join(str(p).replace("\\", "/") for p in classpath)
    # 直接用 subprocess 列表会因为 classpath 太长触发 WinError 206；
    # 用 @argfile，但把 -cp 的值写成带引号的单行参数（避免路径中的空格被拆开）。
    cp_arg = '"' + cp + '"'
    argfile.write_text(
        "--release 25\n-encoding UTF-8\n-nowarn\n-cp\n" + cp_arg + "\n-d\n" + str(CLASSES) + "\n"
        + "\n".join(str(p) for p in sources), encoding="utf-8")
    print("classpath jars:", len(classpath), "| sources:", len(sources))
    r = subprocess.run(["javac", "@" + str(argfile)], capture_output=True)
    if r.returncode:
        print(r.stdout.decode("utf-8", "replace")[-4000:]); print(r.stderr.decode("utf-8", "replace")[-2000:])
        raise SystemExit("javac failed")

    JAR_OUT.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(JAR_OUT, "w", zipfile.ZIP_DEFLATED) as z:
        for root, _, files in __import__("os").walk(CLASSES):
            for f in files:
                p = Path(root) / f
                z.write(p, p.relative_to(CLASSES).as_posix())
        for p in sorted(RES.rglob("*")):
            if p.is_file():
                z.write(p, p.relative_to(RES).as_posix())

    with zipfile.ZipFile(JAR_OUT) as z:
        assert z.testzip() is None, "zip bad"
        fm = json.loads(z.read("fabric.mod.json").decode("utf-8"))
        mx = json.loads(z.read("sanr-carpet.mixins.json").decode("utf-8"))
        assert fm["id"] == "sanr-carpet", fm["id"]
        # 每个声明的 mixin 都必须真的有对应 class，数量不写死
        for m in mx["mixins"]:
            assert f"com/xiaohe66/carpet/mixin/{m}.class" in z.namelist(), m
        print("zip OK | id:", fm["id"], "| version:", fm["version"], "| mixins:", len(mx["mixins"]))
        print("jar:", JAR_OUT, JAR_OUT.stat().st_size, "bytes")


if __name__ == "__main__":
    main()
