"""Exercise the app's actual offline search SQL against SQLite, without Android."""
import base64
import sqlite3
import subprocess

def verify(java, classes):
    db=sqlite3.connect(':memory:')
    db.execute('CREATE TABLE cities(id INTEGER PRIMARY KEY,name TEXT,search TEXT,native TEXT,country TEXT,region TEXT,zone TEXT,lat REAL,lon REAL,population INTEGER)')
    db.execute('CREATE TABLE city_names(name TEXT NOT NULL,city_id INTEGER NOT NULL,PRIMARY KEY(name,city_id)) WITHOUT ROWID')
    fixtures=[(1,'London','london','london','GB',9000000),(2,'London','london','london','CA',400000),(3,'München','munchen','munchen','DE',1500000),(4,'Paris','paris','paris','FR',2000000),(5,'Rome','rome','rome','IT',2800000)]
    db.executemany("INSERT INTO cities VALUES(?,?,?,?,?,'','UTC',0,0,?)",fixtures)
    db.executemany('INSERT INTO city_names VALUES(?,?)',[('london',1),('londra',1),('londres',1),('london',2),('londra',2),('munchen',3),('munich',3),('monaco di baviera',3),('paris',4),('parigi',4),('roma',5),('rome',5)])
    def search(text,country='',enriched=True):
        output=subprocess.check_output([java,'-cp',str(classes),'it.helioveer.app.OfflineCatalogChecks',text,country,str(enriched).lower()],text=True)
        parts=[base64.b64decode(line).decode('utf-8') for line in output.splitlines()]
        return [row[0] for row in db.execute(parts[0],parts[1:])]
    cases=[('Londra','',True,[1,2]),('London','',True,[1,2]),('LONDR','GB',True,[1]),('London','CA',True,[2]),('Munich','',True,[3]),('MÜNCHEN','',True,[3]),('Monaco di Baviera','DE',True,[3]),('Parigi','FR',True,[4]),('Roma','IT',True,[5]),("' OR 1=1 --",'',True,[]),('Lond','',False,[1,2]),('Londra','',False,[])]
    for text,country,enriched,expected in cases:
        assert search(text,country,enriched)==expected,(text,country,expected)
    for i in range(6,36):
        db.execute("INSERT INTO cities VALUES(?, 'London', 'london', 'london', 'GB', '', 'UTC', 0, 0, 1)",(i,))
        db.execute("INSERT INTO city_names VALUES('london',?)",(i,))
    assert len(search('London'))==25,'Result limit'
    assert search('Lon')[:2]==[1,2],'Aliases cannot duplicate city results or displace population order'
    db.close()
    print(f'PASS: {len(cases)+2} SQLite offline search checks')
