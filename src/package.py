from zipfile import ZipFile,ZIP_DEFLATED
from pathlib import Path
import shutil
shutil.copyfile("build/unsigned.apk","build/complete.apk")
with ZipFile("build/complete.apk","a",compression=ZIP_DEFLATED,compresslevel=9) as f:
 f.write("build/dex/classes.dex","classes.dex")
 for name in ("NOTICE.txt","Apache-2.0.txt"):
  f.write("src/"+name,"assets/"+name)
 for arch in ("arm64-v8a","x86_64"):
  f.write("tooling/tunnel/jni/"+arch+"/libwg-go.so","lib/"+arch+"/libwg-go.so")

