# Muse Connect ProGuard / R8 rules
# Compose / Miuix / Material3 は各ライブラリの consumer rules に任せる。
# アプリ側でリフレクションを使う箇所はない。
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
