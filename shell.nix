{ pkgs ? import <nixpkgs> { } }:

pkgs.mkShell {
  packages = [
    pkgs.jdk17
    pkgs.maven
  ];
  JAVA_HOME = "${pkgs.jdk17}/lib/openjdk";
}
