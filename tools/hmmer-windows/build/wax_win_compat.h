/* wax_win_compat.h - POSIX gaps in mingw-w64/UCRT64 for building HMMER 3.4.
 *
 * mingw-w64's <unistd.h> does not declare getuid/geteuid/getgid/getegid/getppid
 * (they are POSIX, not Win32). HMMER's easel.c uses them for cosmetic decisions
 * only:
 *   - esl_fail(): getppid()!=1 decides whether to write to stderr
 *   - esl_tmpfile(): getuid()==geteuid() && getgid()==getegid() decides whether
 *     the temp file can be made private (0600) or not
 * Windows has no such concept, so fixed values are semantically correct:
 * one user, no parent-PID-1 orphaning rule.
 *
 * Macros (not functions) because these symbols are not declared anywhere in
 * the mingw-w64 headers, so there is no declaration to clash with.
 */
#ifndef WAX_WIN_COMPAT_H
#define WAX_WIN_COMPAT_H

#include <stddef.h>

#if defined(_WIN32)

#ifndef getuid
#define getuid()   0
#endif
#ifndef geteuid
#define geteuid()  0
#endif
#ifndef getgid
#define getgid()   0
#endif
#ifndef getegid
#define getegid()  0
#endif
#ifndef getppid
#define getppid()  1
#endif

/* --- mmap/munmap -------------------------------------------------------
 * easel/esl_buffer.c compiles buffer_init_file_mmap() unconditionally and
 * therefore needs mmap()/munmap() symbols to exist at compile time, even
 * though on a non-_POSIX_VERSION platform the mmap path is never taken at
 * runtime (esl_buffer_Open only calls it inside "#ifdef _POSIX_VERSION").
 * So these stubs satisfy the compiler and fail closed with ENOSYS. Behaviour
 * on Windows is the intended read-into-buffer path; Linux/macOS are untouched.
 */
#include <errno.h>

#ifndef MAP_FAILED
#define MAP_FAILED ((void *) -1)
#endif
#ifndef PROT_NONE
#define PROT_NONE  0x0
#define PROT_READ  0x1
#define PROT_WRITE 0x2
#endif
#ifndef MAP_SHARED
#define MAP_SHARED  0x01
#define MAP_PRIVATE 0x02
#endif

static __inline void *wax_mmap_unsupported(void *addr, size_t len, int prot,
                                          int flags, int fd, long offset)
{ (void)addr; (void)len; (void)prot; (void)flags; (void)fd; (void)offset;
  errno = ENOSYS; return MAP_FAILED; }

static __inline int wax_munmap_unsupported(void *addr, size_t len)
{ (void)addr; (void)len; errno = ENOSYS; return -1; }

#ifndef mmap
#define mmap(a,l,p,f,fd,o)  wax_mmap_unsupported((a),(l),(p),(f),(fd),(o))
#endif
#ifndef munmap
#define munmap(a,l)         wax_munmap_unsupported((a),(l))
#endif

/* --- ctime_r -----------------------------------------------------------
 * mingw-w64/UCRT provides ctime()/ctime_s() but not the POSIX reentrant
 * ctime_r(). HMMER uses it only to stamp a creation date into an HMM file
 * header (p7_hmm.c). ctime() returns a static buffer; we copy it out, which
 * gives the same observable result inside a single-threaded write path and
 * keeps the caller's 26-byte contract.
 */
#include <time.h>
#include <string.h>

static __inline char *wax_ctime_r(const time_t *t, char *buf)
{
  const char *s = ctime(t);
  if (s == NULL) return NULL;
  memcpy(buf, s, 26);
  buf[25] = '\0';
  return buf;
}
#ifndef ctime_r
#define ctime_r(t,b) wax_ctime_r((t),(b))
#endif

#endif /* _WIN32 */
#endif /* WAX_WIN_COMPAT_H */
