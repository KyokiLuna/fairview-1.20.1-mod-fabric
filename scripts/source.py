"""Export the editable project without launch directories, local saves or caches."""
from pathlib import Path
from zipfile import ZipFile,ZIP_DEFLATED
from hashlib import sha256
base=Path(__file__).resolve().parents[1]
out=base/'dist'/'Fairmont-Campaign-0.3.0-Source.zip'
out.parent.mkdir(exist_ok=True)
with ZipFile(out,'w',ZIP_DEFLATED,compresslevel=7) as archive:
    for group in ['LICENSE','.gitattributes','.gitignore','gradlew','gradlew.bat','build.gradle','settings.gradle','README.md','CAMPAIGN.md','FAIRMONT-II-AUDIT.md','gradle','scripts','art','src','verification/fairview']:
        start=base/group
        for f in sorted(start.rglob('*')) if start.is_dir() else [start]:
            if f.is_file() and '__pycache__' not in f.parts:
                archive.write(f,'Fairmont-Campaign/'+f.relative_to(base).as_posix())
with ZipFile(out) as archive:
    assert not archive.testzip()
    assert 'Fairmont-Campaign/src/main/resources/leads.txt' in archive.namelist()
    assert 'Fairmont-Campaign/gradle/wrapper/gradle-wrapper.jar' in archive.namelist()
print(out,sha256(out.read_bytes()).hexdigest())
