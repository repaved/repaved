# Rules for the optimizer, on top of Android's own. The car build and
# the release build both use them.

# Keep the real names of classes and methods.
#
# The app writes a crash down itself, on the unit, because Android 10
# keeps no record. With every name shortened to something like "m3",
# that record says nothing to the person who opens it. With real
# names, it says what kind of error it was and which part of the app
# it passed through.
#
# The code is public, so short names hide nothing. The optimizer still
# removes what is unused and still makes the code faster. Only the
# names stay. It costs about 0.3 MB in a 44 MB app.
#
# File names and line numbers still need the table that the build
# makes. app/AGENTS.md says how to get them back.
-dontobfuscate
