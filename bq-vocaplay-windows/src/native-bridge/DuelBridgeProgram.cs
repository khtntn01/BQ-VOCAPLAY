using System;
using System.Diagnostics;
using System.Threading;

namespace BQVocaPlayNativeBridge
{
    static class DuelBridgeProgram
    {
        static void Main(string[] args)
        {
            int parentPid = 0;
            if (args != null && args.Length >= 2 && args[0] == "--parent-pid")
            {
                int.TryParse(args[1], out parentPid);
            }

            using (var bridge = new DuelNativeBridge())
            {
                if (!bridge.Start())
                {
                    Environment.ExitCode = 0; // Another bridge instance may already hold 18880
                    return;
                }

                Console.WriteLine("BQ_DUEL_BRIDGE_READY 18880");
                Console.Out.Flush();

                if (parentPid > 0)
                {
                    try
                    {
                        var parent = Process.GetProcessById(parentPid);
                        parent.WaitForExit();
                    }
                    catch
                    {
                        Thread.Sleep(500);
                    }
                }
                else
                {
                    while (Console.ReadLine() != null) { }
                }
            }
        }
    }
}
