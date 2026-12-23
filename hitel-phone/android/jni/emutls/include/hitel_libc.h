/* 안드로이드 NDK 없이 emutls.c 를 빌드하기 위한 최소 선언 (arm64 bionic 의 형식과 크기) */
#pragma once
#include <stddef.h>
#include <stdint.h>
#include <stdbool.h>
void *malloc(size_t); void *calloc(size_t, size_t); void *realloc(void *, size_t); void free(void *); void abort(void) __attribute__((noreturn));
void *memcpy(void *, const void *, size_t); void *memset(void *, int, size_t);
typedef int pthread_key_t; typedef int pthread_once_t; typedef struct { int32_t p[10]; } pthread_mutex_t;
#define PTHREAD_ONCE_INIT 0
#define PTHREAD_MUTEX_INITIALIZER { { 0 } }
int pthread_key_create(pthread_key_t *, void (*)(void *)); int pthread_once(pthread_once_t *, void (*)(void));
int pthread_key_delete(pthread_key_t); int pthread_setspecific(pthread_key_t, const void *); void *pthread_getspecific(pthread_key_t);
int pthread_mutex_lock(pthread_mutex_t *); int pthread_mutex_unlock(pthread_mutex_t *);
