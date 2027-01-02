# Rules for the optimizer, on top of Android's own. The car build and
# the release build both use them.

# Do not shorten the names of classes and methods.
#
# The app writes a crash down itself, on the unit, because Android 10
# keeps no record. With every name shortened to something like "m3",
# even the kind of error can be unreadable. This keeps that readable.
#
# It does not make a raw trace true. The optimizer still merges
# classes and moves code, so a frame can name a class that had nothing
# to do with the crash. Only the table that the build writes,
# mapping.txt, gives real names, files and lines. app/AGENTS.md says
# to keep it with every car build, and how to use it.
#
# The code is public, so short names hide nothing. The optimizer works
# as hard as before. It costs about 0.3 MB in a 44 MB app.
-dontobfuscate
