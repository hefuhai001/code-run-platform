export interface LanguageOption {
  value: string
  label: string
  defaultCode: string
}

export const languages: LanguageOption[] = [
  {
    value: 'c',
    label: 'C',
    defaultCode: `#include <stdio.h>

int main(int argc, char *argv[]) {
    printf("Hello from C!\\n");
    for (int i = 1; i < argc; i++) {
        printf("arg[%d] = %s\\n", i, argv[i]);
    }
    return 0;
}`,
  },
  {
    value: 'cpp',
    label: 'C++',
    defaultCode: `#include <iostream>

int main(int argc, char *argv[]) {
    std::cout << "Hello from C++!" << std::endl;
    for (int i = 1; i < argc; i++) {
        std::cout << "arg[" << i << "] = " << argv[i] << std::endl;
    }
    return 0;
}`,
  },
  {
    value: 'java',
    label: 'Java',
    defaultCode: `public class Main {
    public static void main(String[] args) {
        System.out.println("Hello from Java!");
        for (int i = 0; i < args.length; i++) {
            System.out.println("arg[" + i + "] = " + args[i]);
        }
    }
}`,
  },
  {
    value: 'python',
    label: 'Python',
    defaultCode: `import sys

print("Hello from Python!")
for i, arg in enumerate(sys.argv[1:], start=1):
    print(f"arg[{i}] = {arg}")`,
  },
  {
    value: 'javascript',
    label: 'JavaScript',
    defaultCode: `console.log("Hello from JavaScript!");
process.argv.slice(2).forEach((arg, i) => {
    console.log(\`arg[\${i + 1}] = \${arg}\`);
});`,
  },
  {
    value: 'rust',
    label: 'Rust',
    defaultCode: `fn main() {
    println!("Hello from Rust!");
    for (i, arg) in std::env::args().enumerate().skip(1) {
        println!("arg[{}] = {}", i, arg);
    }
}`,
  },
  {
    value: 'go',
    label: 'Go',
    defaultCode: `package main

import (
    "fmt"
    "os"
)

func main() {
    fmt.Println("Hello from Go!")
    for i, arg := range os.Args[1:] {
        fmt.Printf("arg[%d] = %s\\n", i+1, arg)
    }
}`,
  },
  {
    value: 'dotnet',
    label: 'C#',
    defaultCode: `using System;

foreach (var arg in Args)
{
    Console.WriteLine($"arg = {arg}");
}
Console.WriteLine("Hello from C#!");`,
  },
]
