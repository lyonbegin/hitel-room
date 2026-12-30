cd /tmp/w/diy
for K in $1; do rm -rf o$K; mkdir -p o$K; PALK=$K PPU=84 SPP=24 python3 dp.py $(cat full.txt) 2>&1 | grep "DONE\|FAIL\|Error" > l$K.txt; echo END >> l$K.txt; done
