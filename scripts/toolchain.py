"""Resolve the JDK without embedding a developer-specific filesystem path."""
from pathlib import Path
import os
import shutil

ROOT=Path(__file__).resolve().parents[1]
def java_tool(name,jdk=None):
    home=jdk or os.environ.get('JAVA_HOME')
    if home:
        path=Path(home)/'bin'/(name+('.exe' if os.name=='nt' else ''))
        if path.is_file():return str(path)
    executable=shutil.which(name)
    if executable:return executable
    raise SystemExit(f'{name} not found. Install JDK 17 and set JAVA_HOME or pass --jdk.')
