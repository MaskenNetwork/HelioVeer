"""Check both Android dictionaries and their format contracts before building."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

ROOT=Path(__file__).resolve().parent
def strings(folder):
    elements=ET.parse(ROOT/'res'/folder/'strings.xml').getroot().findall('string')
    result={node.attrib['name']:node.text or '' for node in elements}
    assert len(result)==len(elements),'Duplicate string resource'
    return result

def verify():
    english,italian=strings('values'),strings('values-it')
    assert english.keys()==italian.keys(),'Incomplete language dictionary'
    placeholders=re.compile(r'%(?:\d+\$)?[-#+ 0,(]*\d*(?:\.\d+)?[a-zA-Z]')
    for key in english:
        assert english[key].strip() and italian[key].strip(),f'Empty resource: {key}'
        assert sorted(placeholders.findall(english[key]))==sorted(placeholders.findall(italian[key])),f'Format mismatch: {key}'
    sources='\n'.join(path.read_text(encoding='utf-8') for path in (ROOT/'src').rglob('*.java'))
    references=set(re.findall(r'(?<![\w.])R\.string\.(\w+)',sources))
    assert not references-english.keys(),f'Missing resources: {references-english.keys()}'
    print(f'PASS: {len(english)} English/Italian resources; matching placeholders and source references',flush=True)
    return len(english)

if __name__=='__main__':verify()
