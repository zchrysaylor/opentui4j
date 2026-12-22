package io.github.zchrysaylor.opentui4j.nativeapi;

import io.github.zchrysaylor.opentui4j.sys.OpenTuiConstants;
import io.github.zchrysaylor.opentui4j.sys.OpenTuiStructs.OtSessionProgramResume;
import java.lang.foreign.MemorySegment;
import java.nio.ByteOrder;
import java.util.List;

/**
 * One OSC 7577 Program Resume Protocol report: the command that brings the program back after the terminal restarts.
 *
 * @param argv 1 to 64 elements; the first is a bare command name or an absolute path
 * @param cwd an absolute working directory, or {@code null}
 */
public record ProgramResume(List<String> argv, String cwd) {
    public ProgramResume {
        argv = List.copyOf(argv);
        if (argv.isEmpty() || argv.size() > 64) {
            throw new IllegalArgumentException("a program resume report needs 1 to 64 arguments, got " + argv.size());
        }
    }

    public static ProgramResume of(String... argv) {
        return new ProgramResume(List.of(argv), null);
    }

    public static ProgramResume of(List<String> argv) {
        return new ProgramResume(argv, null);
    }

    public ProgramResume withCwd(String value) {
        return new ProgramResume(argv, value);
    }

    /**
     * The {@code OT_CONTROL_PROGRAM_RESUME} payload: the record, each element's length, then the token, cwd, and
     * element bytes. A {@code null} {@code resume} clears the terminal's record.
     */
    static byte[] payload(ProgramResume resume, String token, long pid, long epochSeconds) {
        if (pid <= 0 || pid > 0xFFFF_FFFFL) {
            throw new IllegalArgumentException("pid must be a positive 32-bit number, got " + pid);
        }
        if (epochSeconds <= 0) {
            throw new IllegalArgumentException("epochSeconds must be positive, got " + epochSeconds);
        }
        List<String> argv = resume == null ? List.of() : resume.argv;
        byte[][] text = new byte[2 + argv.size()][];
        text[0] = Native.utf8(token);
        text[1] = Native.utf8(resume == null ? null : resume.cwd);
        MemorySegment header = MemorySegment.ofArray(new byte[OtSessionProgramResume.SIZE + 4 * argv.size()]);
        header.set(Native.U64, OtSessionProgramResume.TIME_OFFSET, epochSeconds);
        header.set(Native.U32, OtSessionProgramResume.PID_OFFSET, (int) pid);
        header.set(Native.U32, OtSessionProgramResume.FLAGS_OFFSET,
                resume == null ? OpenTuiConstants.OT_PROGRAM_RESUME_CLEAR : 0);
        header.set(Native.U32, OtSessionProgramResume.TOKEN_LEN_OFFSET, text[0].length);
        header.set(Native.U32, OtSessionProgramResume.CWD_LEN_OFFSET, text[1].length);
        header.set(Native.U32, OtSessionProgramResume.ARGC_OFFSET, argv.size());
        for (int i = 0; i < argv.size(); i++) {
            text[2 + i] = Native.utf8(argv.get(i));
            header.set(Native.U32.withOrder(ByteOrder.LITTLE_ENDIAN), OtSessionProgramResume.SIZE + 4L * i,
                    text[2 + i].length);
        }
        return Native.concat(Native.heapBytes(header), text);
    }
}
