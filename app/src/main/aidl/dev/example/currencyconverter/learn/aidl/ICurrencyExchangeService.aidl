// AIDL interface definition. The Android Gradle Plugin's AIDL compiler reads this file and
// generates a Java interface (ICurrencyExchangeService) containing:
//   - Stub  : an abstract, server-side base class that implements IBinder and does the work of
//             unmarshaling an incoming transaction and dispatching it to your real implementation.
//   - Stub.Proxy : a client-side implementation returned by Stub.asInterface() when the binder
//             lives in another process — every method marshals its arguments into a Parcel and
//             blocks on IBinder.transact() until the reply comes back.
// See docs/05-aidl-ipc-binder.md for the full mental model.
package dev.example.currencyconverter.learn.aidl;

interface ICurrencyExchangeService {
    double convert(double amount, double rate);
    int getServicePid();
}
