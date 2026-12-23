#pragma once
#include "hitel_libc.h"
#define COMPILER_RT_ABI
#define COMPILE_TIME_ASSERT(e) _Static_assert(e, "size")
