# CM-RestAPI

## Overview

{**The following is the description of Gitee. You can replace it as required.**
Gitee is a Git-based code hosting platform (also supports SVN) launched by OSChina. It serves as a stable, efficient, and secure cloud software development collaboration platform for developers.
Individuals, teams, and enterprises can use Gitee for code hosting, project management, and collaborative development. For enterprise projects, see [https://gitee.com/enterprises](https://gitee.com/enterprises)}.

## Software Architecture

A description of the software architecture.

## Compilation Tutorial

1. Download the CM-RestApi code.

    ```
    git clone https://gitcode.com/opengauss/CM-RestAPI.git
    ```

2. Modify the `pom.xml` file to configure the project. Ensure that the configuration in the `pom.xml` file is the same as that in the environment.

3. Run the script to generate the installation package. After execution, a JAR file will be created in the `./CM-RestAPI/target` directory.

    ```
    cd ./CM-RestAPI
    sh build.sh
    ```

4. Input only digits, letters, underscores (_), and hyphens (-). Other characters are not allowed.

## Environment Configuration

The following uses the Java 17 and Maven 3.9.9 environments as an example.

1. Install Maven 3.9.9 and Java 17.

2. Add the environment variables to the `~/.bashrc` file of the current user.

    ```
    export JAVA_HOME=/usr/lib/jvm/java-17-openjdk
    export PATH=$JAVA_HOME/bin:$PATH
    export MAVEN_HOME=/home/omm/pkg/apache-maven-3.9.9
    export PATH=$MAVEN_HOME/bin:$PATH
    ```

3. Check whether the configuration is successful.

    ```
    [omm@openGauss pkg]$ mvn --version 
    Apache Maven 3.9.9 (8e8579a9e76f7d015ee5ec7bfcdc97d260186937)
    Maven home: /home/rest/pkg/apache-maven-3.9.9
    Java version: 17.0.15, vendor: BiSheng, runtime: /usr/lib/jvm/java-17-openjdk-17.0.15.6-4.oe2203sp4.aarch64
    Default locale: en_US, platform encoding: UTF-8
    OS name: "linux", version: "5.10.0-216.0.0.115.oe2203sp4.aarch64", arch: "aarch64", family: "unix"
    ```

## Installation Process

For details, see the official document [Introduction to REST APIs](https://docs.opengauss.org/en/docs/latest/tool_and_commandreference/features.html#cluster-information-query-and-push).

## Contributions

1. Fork this repository.
2. Create a Feat_xxx branch.
3. Commit the code.
4. Create a pull request.

## References

1. Use the file naming pattern `README\_xx.md` to indicate a supported language (for example, `README\_en.md`).
2. Gitee blogs: [blog.gitee.com](https://blog.gitee.com)
3. Excellent open-source projects on Gitee: [https://gitee.com/explore](https://gitee.com/explore)
4. Most valuable projects on Gitee: [GVP](https://gitee.com/gvp)
5. User manual provided by Gitee: [https://gitee.com/help](https://gitee.com/help)
6. Gitee Stars, a column showcasing outstanding members of Gitee: [https://gitee.com/gitee-stars/](https://gitee.com/gitee-stars/)
