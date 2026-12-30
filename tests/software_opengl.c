/* Only for testing on Linux computers without a graphics card.
 *
 * Without a graphics card, OpenGL is done by the software renderer of Mesa.
 * In some versions of Mesa, glXQueryDrawable crashes when it is asked for
 * the swap interval, as the OpenGL library that Processing uses (JOGL) does.
 * Preloading this library answers that question, instead of Mesa.
 *
 * Usage:
 *
 *   gcc -shared -fPIC -o software_opengl.so tests/software_opengl.c -ldl
 *   LD_PRELOAD=./software_opengl.so [command]
 */
#define _GNU_SOURCE
#include <dlfcn.h>
#include <string.h>

typedef void* (*dlsym_type)(void*, const char*);
typedef void* (*get_address_type)(const char*);
typedef void (*query_type)(void*, unsigned long, int, unsigned int*);

static dlsym_type real_dlsym;
static get_address_type real_get_address;
static query_type real_query;

/* From the OpenGL header 'glxext.h' */
#define GLX_SWAP_INTERVAL_EXT 0x20F1
#define GLX_MAX_SWAP_INTERVAL_EXT 0x20F2
#define GLX_LATE_SWAPS_TEAR_EXT 0x20F3

static void query_drawable(void* display, unsigned long drawable, int attribute, unsigned int* value)
{
  if (attribute >= GLX_SWAP_INTERVAL_EXT && attribute <= GLX_LATE_SWAPS_TEAR_EXT)
  {
    *value = 0;
    return;
  }
  real_query(display, drawable, attribute, value);
}

static void* get_address(const char* name)
{
  void* const address = real_get_address(name);
  if (strcmp(name, "glXQueryDrawable") != 0) return address;
  real_query = (query_type)address;
  return (void*)query_drawable;
}

void* dlsym(void* handle, const char* name)
{
  if (!real_dlsym) real_dlsym = (dlsym_type)dlvsym(RTLD_NEXT, "dlsym", "GLIBC_2.2.5");
  void* const address = real_dlsym(handle, name);
  if (address && strcmp(name, "glXQueryDrawable") == 0)
  {
    real_query = (query_type)address;
    return (void*)query_drawable;
  }
  if (address && (strcmp(name, "glXGetProcAddressARB") == 0 || strcmp(name, "glXGetProcAddress") == 0))
  {
    real_get_address = (get_address_type)address;
    return (void*)get_address;
  }
  return address;
}
