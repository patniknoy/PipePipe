"""Gives the build its own app ID, name, version and APK filename. Fails if the original changed too much."""
import re
import sys

path, upstream, build = sys.argv[1:4]
text = open(path, encoding="utf-8").read()


def sub(pattern, replacement):
    global text
    text, count = re.subn(pattern, lambda _: replacement, text)
    if count != 1:
        sys.exit(f"::error::{path}: expected 1 match for {pattern!r}, found {count}")


sub(r'def appVersionName = "%s"' % re.escape(upstream), f'def appVersionName = "{upstream}-zoom.{build}"')
sub(r'applicationIdSuffix "\.debug"', 'applicationIdSuffix ".portraitzoom"')
sub(r'"PipePipe Debug"', '"PipePipe Portrait Zoom"')
sub(r'"PipePipe_\$\{appVersionName\}-', '"PipePipe-PortraitZoom_${appVersionName}_')
open(path, "w", encoding="utf-8").write(text)
