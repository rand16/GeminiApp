package com.example.geminiapp.feature.appfunctions

import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint

@AppFunctionServiceEntryPoint(
    serviceName = "MyGeneratedAppFunctionService",
    appFunctionXmlFileName = "my_app_functions"
)
abstract class MyAppFunctionService : AppFunctionService() {

    // この KDoc は AI エージェント向けの説明として Android に登録される
    /**
     * Returns a greeting that includes the given name.
     *
     * @param name The name of the person to greet.
     * @return The greeting text.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun greet(name: String): String {
        return "Hello, $name! Executed via AppFunction Service."
    }
}
