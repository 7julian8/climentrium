/* Tiny "java" program for the Android runtime: hands the arguments to JLI_Launch in libjli. */
extern void *dlopen(const char*,int); extern void *dlsym(void*,const char*); extern void exit(int);
extern void __libc_init(void*,void(*)(void),int(*)(int,char**,char**),void*);
typedef int (*jli)(int,char**,int,const char**,int,const char**,const char*,const char*,const char*,const char*,unsigned char,unsigned char,unsigned char,int);
static int run(int argc,char**argv,char**env){
  void*h=dlopen("libjli.so",2); jli f=h?(jli)dlsym(h,"JLI_Launch"):0; if(!f) return 127;
  return f(argc,argv,0,0,0,0,"25","25","java","openjdk",0,1,0,0);
}
static void start(void*raw){ static void*none[4]; __libc_init(raw,0,run,none); }
__attribute__((naked)) void _start(void){ __asm__("mov x29,#0\n mov x0,sp\n bl start_c\n"); }
void start_c(void*raw){ start(raw); }
