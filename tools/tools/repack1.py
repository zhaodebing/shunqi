import sys, zipfile, shutil

src, dst, entry, newfile = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]
zin = zipfile.ZipFile(src)
zout = zipfile.ZipFile(dst, 'w')
data = open(newfile, 'rb').read()
count = 0
for e in zin.infolist():
    if e.filename == entry:
        zi = zipfile.ZipInfo(e.filename, date_time=e.date_time)
        zi.compress_type = e.compress_type
        zi.external_attr = e.external_attr
        zi.create_system = e.create_system
        zout.writestr(zi, data)
        count += 1
    else:
        zi = zipfile.ZipInfo(e.filename, date_time=e.date_time)
        zi.compress_type = e.compress_type
        zi.external_attr = e.external_attr
        zi.create_system = e.create_system
        zout.writestr(zi, zin.read(e.filename))
zout.close()
print('replaced', count, entry, '->', dst)
