#!/bin/bash
# Final Windows build: HMMER 3.4 + LLP64 fix, MSYS2 UCRT64 native, -O2 static.
set -e
export MSYSTEM=UCRT64
export PATH=/ucrt64/bin:/usr/bin:$PATH

BUILD=/c/waxv4/build6
STUB=/c/waxv4/stub
CFL="-O2 -I$STUB -include wax_win_compat.h"

cd $BUILD/hmmer-3.4

if [ ! -f Makefile ]; then
  ./configure CFLAGS="$CFL" LDFLAGS="-static" > /c/waxv4/configure6.log 2>&1 || { tail -30 /c/waxv4/configure6.log; exit 1; }
fi
if [ ! -f .trimmed ]; then
  sed -i '/hmmdmstr/d; /hmmdwrkr/d; /hmmwmstr/d; /hmmpgmd/d; /hmmd_search_status/d; /hmmdutils/d; /mpisupport/d; /nhmmer/d; /nhmmscan/d' src/Makefile
  touch .trimmed
fi

echo "== easel =="
make -C easel -j6 libeasel.a > /c/waxv4/log6_easel.log 2>&1 || { echo EASEL_FAIL; grep "error:" /c/waxv4/log6_easel.log|head; exit 1; }
echo "== libdivsufsort =="
make -C libdivsufsort -j6 > /c/waxv4/log6_div.log 2>&1 || { echo DIV_FAIL; tail -10 /c/waxv4/log6_div.log; exit 1; }
echo "== impl_sse =="
make -C src/impl_sse -j6 > /c/waxv4/log6_sse.log 2>&1 || { echo SSE_FAIL; grep "error:" /c/waxv4/log6_sse.log|head; exit 1; }
echo "== hmmsearch + hmmbuild =="
make -C src -j6 hmmsearch hmmbuild > /c/waxv4/log6_src.log 2>&1 || { echo SRC_FAIL; grep -E "error:|undefined" /c/waxv4/log6_src.log|head -20; exit 1; }

strip src/hmmsearch.exe src/hmmbuild.exe 2>/dev/null || true
ls -la src/hmmsearch.exe src/hmmbuild.exe
md5sum src/hmmsearch.exe src/hmmbuild.exe
