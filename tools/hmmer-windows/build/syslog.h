/* Minimal syslog.h stub for MinGW/UCRT64 builds of HMMER.
 * HMMER's easel.c logs failures via vsyslog(); Windows has no syslog.
 * These no-ops keep the code paths compiling; logging is simply dropped. */
#ifndef WAX_SYSLOG_STUB_H
#define WAX_SYSLOG_STUB_H

#include <stdarg.h>

#define LOG_EMERG   0
#define LOG_ALERT   1
#define LOG_CRIT    2
#define LOG_ERR     3
#define LOG_WARNING 4
#define LOG_NOTICE  5
#define LOG_INFO    6
#define LOG_DEBUG   7

#define LOG_PID     0x01
#define LOG_CONS    0x02
#define LOG_USER    (1<<3)

#ifdef __cplusplus
extern "C" {
#endif

static __inline void openlog(const char *ident, int option, int facility)
{ (void)ident; (void)option; (void)facility; }

static __inline void closelog(void) { }

static __inline void vsyslog(int priority, const char *format, va_list ap)
{ (void)priority; (void)format; (void)ap; }

static __inline void syslog(int priority, const char *format, ...)
{ (void)priority; (void)format; }

#ifdef __cplusplus
}
#endif

#endif /* WAX_SYSLOG_STUB_H */
