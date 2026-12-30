cd /tmp/w/scn; export PCT=35 SPP=8
for f in level "course 0" "course 1" "course 2" book exam intro pay shop stage mood; do set -- $f; s=$(date +%s); IDX=${2:-0} OUTP=/tmp/w/scn/ timeout 900 python3 $1.py > log_$1$2.txt 2>&1; echo "$f $? $(( $(date +%s)-s ))s" >> low.log; done; echo LOWEND >> low.log
